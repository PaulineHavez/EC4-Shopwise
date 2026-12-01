package com.shopwise.app.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.User;
import com.shopwise.app.support.IntegrationTest;

/**
 * /api/commands (sales). Focus on what unit tests cannot see:
 * the transaction (stock and sale saved together, or nothing at all), the JSON and the database state.
 */
class CommandApiIT extends IntegrationTest {

    private static final String MERCHANT_EMAIL = "john.smith@shopwise.com";
    private static final String CUSTOMER_EMAIL = "jane.doe@shopwise.com";

    private Merchant merchant;
    private User customer;
    private Product shoes;  // 100.00 €, 5 in stock
    private Product socks;  // 10.00 €, 3 in stock

    @BeforeEach
    void givenAMerchantWithTwoProductsAndACustomer() {
        merchant = db.merchant(MERCHANT_EMAIL, "12345678900011");
        customer = db.customer(CUSTOMER_EMAIL);
        shoes = db.product(merchant, "Chaussures running", "100.00", Product.Status.DISPONIBLE, 5);
        socks = db.product(merchant, "Chaussettes techniques", "10.00", Product.Status.DISPONIBLE, 3);
    }

    private String saleOf(UUID firstProduct, int firstQuantity, UUID secondProduct, int secondQuantity) {
        return """
                {"userId": "%s", "lines": [
                    {"productId": "%s", "quantity": %d},
                    {"productId": "%s", "quantity": %d}
                ]}
                """.formatted(customer.getId(), firstProduct, firstQuantity, secondProduct, secondQuantity);
    }

    // ---------- create ----------

    @Test
    void create_returns201AndSavesTheSaleItsLinesAndTheNewStocks() throws Exception {
        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saleOf(shoes.getId(), 2, socks.getId(), 3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.total").value(230.00))
                .andExpect(jsonPath("$.userId").value(customer.getId().toString()))
                .andExpect(jsonPath("$.merchantId").value(merchant.getId().toString()))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].productPrice").value(100.00));

        assertThat(db.count("COMMANDS")).isEqualTo(1);
        assertThat(db.count("COMMAND_LINES")).isEqualTo(2);
        assertThat(db.stockQuantity(shoes.getId())).isEqualTo(3);
        assertThat(db.stockQuantity(socks.getId())).isZero();
    }

    @Test
    void create_returns409AndRollsEverythingBackWhenTheSecondLineHasNotEnoughStock() throws Exception {
        // First line is valid (its stock is decremented in memory), second one fails
        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saleOf(shoes.getId(), 2, socks.getId(), 4)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));

        assertThat(db.count("COMMANDS")).isZero();
        assertThat(db.count("COMMAND_LINES")).isZero();
        assertThat(db.stockQuantity(shoes.getId())).isEqualTo(5);
        assertThat(db.stockQuantity(socks.getId())).isEqualTo(3);
    }

    @Test
    void create_returns403AndRollsBackWhenAProductBelongsToAnotherMerchant() throws Exception {
        Merchant other = db.merchant("other.merchant@shopwise.com", "98765432100022");
        Product otherProduct = db.product(other, "Casque audio", "79.00", Product.Status.DISPONIBLE, 4);

        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saleOf(shoes.getId(), 1, otherProduct.getId(), 1)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("does not belong to this merchant")));

        assertThat(db.count("COMMANDS")).isZero();
        assertThat(db.stockQuantity(shoes.getId())).isEqualTo(5);
        assertThat(db.stockQuantity(otherProduct.getId())).isEqualTo(4);
    }

    @Test
    void create_returns400WhenTheSaleHasNoLine() throws Exception {
        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"userId": "%s", "lines": []}
                                """.formatted(customer.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.lines").value("A sale must contain at least one line"));

        assertThat(db.count("COMMANDS")).isZero();
    }

    @Test
    void create_returns400WhenAQuantityIsNotANumber() throws Exception {
        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"userId": "%s", "lines": [{"productId": "%s", "quantity": "two"}]}
                                """.formatted(customer.getId(), shoes.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Malformed request body")));
    }

    @Test
    void create_returns403ForACustomer() throws Exception {
        mvc.perform(post("/api/commands")
                        .header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(saleOf(shoes.getId(), 1, socks.getId(), 1)))
                .andExpect(status().isForbidden());

        assertThat(db.count("COMMANDS")).isZero();
        assertThat(db.stockQuantity(shoes.getId())).isEqualTo(5);
    }

    // ---------- read ----------

    @Test
    void getAll_returnsTheSalesStoredInDatabaseMostRecentFirst() throws Exception {
        Command older = db.sale(customer, shoes, 1, LocalDateTime.of(2026, 1, 10, 9, 0));
        Command newer = db.sale(customer, socks, 2, LocalDateTime.of(2026, 1, 20, 9, 0));

        mvc.perform(get("/api/commands").header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(newer.getId().toString()))
                .andExpect(jsonPath("$[1].id").value(older.getId().toString()));
    }

    @Test
    void getAll_returns401WithoutToken() throws Exception {
        mvc.perform(get("/api/commands"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getById_returnsTheSaleWithItsLines() throws Exception {
        Command sale = db.sale(customer, shoes, 2, LocalDateTime.of(2026, 1, 10, 9, 0));

        mvc.perform(get("/api/commands/{id}", sale.getId()).header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(200.00))
                .andExpect(jsonPath("$.createdAt").value("2026-01-10T09:00:00"))
                .andExpect(jsonPath("$.lines.length()").value(1))
                .andExpect(jsonPath("$.lines[0].productId").value(shoes.getId().toString()))
                .andExpect(jsonPath("$.lines[0].quantity").value(2))
                .andExpect(jsonPath("$.lines[0].commandId").value(sale.getId().toString()));
    }

    @Test
    void getById_returns404WhenTheSaleDoesNotExist() throws Exception {
        mvc.perform(get("/api/commands/{id}", UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ---------- update / delete ----------

    @Test
    void update_returns200AndStoresTheNewTotal() throws Exception {
        Command sale = db.sale(customer, shoes, 2, LocalDateTime.of(2026, 1, 10, 9, 0));

        mvc.perform(put("/api/commands/{id}", sale.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"total": 180.00}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(180.00));

        assertThat(db.commandTotal(sale.getId())).isEqualByComparingTo("180.00");
    }

    @Test
    void delete_returns204AndRemovesTheSaleWithItsLines() throws Exception {
        Command sale = db.sale(customer, shoes, 2, LocalDateTime.of(2026, 1, 10, 9, 0));

        mvc.perform(delete("/api/commands/{id}", sale.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL)))
                .andExpect(status().isNoContent());

        assertThat(db.count("COMMANDS")).isZero();
        assertThat(db.count("COMMAND_LINES")).isZero();
    }
}
