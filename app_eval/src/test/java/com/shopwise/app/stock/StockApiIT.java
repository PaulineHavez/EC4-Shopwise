package com.shopwise.app.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.support.IntegrationTest;

/** /api/stocks: reading requires a login, changes require the MERCHANT role. */
class StockApiIT extends IntegrationTest {

    private static final String MERCHANT_EMAIL = "john.smith@shopwise.com";
    private static final String CUSTOMER_EMAIL = "jane.doe@shopwise.com";

    private Merchant merchant;
    private Product product; // has a stock of 5

    @BeforeEach
    void givenAProductWithItsStock() {
        merchant = db.merchant(MERCHANT_EMAIL, "12345678900011");
        db.customer(CUSTOMER_EMAIL);
        product = db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);
    }

    // ---------- read ----------

    @Test
    void getAll_returnsTheStocksStoredInDatabaseToALoggedInUser() throws Exception {
        mvc.perform(get("/api/stocks").header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].productId").value(product.getId().toString()))
                .andExpect(jsonPath("$[0].quantity").value(5))
                .andExpect(jsonPath("$[0].alertThreshold").value(2));
    }

    @Test
    void getAll_returns401WithoutToken() throws Exception {
        mvc.perform(get("/api/stocks"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- create ----------

    @Test
    void create_returns201AndLinksTheStockToTheProduct() throws Exception {
        Product withoutStock = db.productWithoutStock(merchant, "Gourde souple", "19.90", Product.Status.DISPONIBLE);

        mvc.perform(post("/api/stocks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"productId": "%s", "quantity": 12, "alertThreshold": 3}
                                """.formatted(withoutStock.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId").value(withoutStock.getId().toString()))
                .andExpect(jsonPath("$.quantity").value(12));

        assertThat(db.stockQuantity(withoutStock.getId())).isEqualTo(12);
    }

    @Test
    void create_returns409AndKeepsTheExistingStockWhenProductAlreadyHasOne() throws Exception {
        mvc.perform(post("/api/stocks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"productId": "%s", "quantity": 99, "alertThreshold": 3}
                                """.formatted(product.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already has a stock")));

        assertThat(db.count("STOCKS")).isEqualTo(1);
        assertThat(db.stockQuantity(product.getId())).isEqualTo(5);
    }

    @Test
    void create_returns403ForACustomer() throws Exception {
        Product withoutStock = db.productWithoutStock(merchant, "Gourde souple", "19.90", Product.Status.DISPONIBLE);

        mvc.perform(post("/api/stocks")
                        .header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"productId": "%s", "quantity": 12, "alertThreshold": 3}
                                """.formatted(withoutStock.getId())))
                .andExpect(status().isForbidden());

        assertThat(db.count("STOCKS")).isEqualTo(1);
    }

    // ---------- update ----------

    @Test
    void update_returns200AndStoresTheNewQuantity() throws Exception {
        mvc.perform(put("/api/stocks/{id}", product.getStock().getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"quantity": 0, "alertThreshold": 4}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.alertThreshold").value(4));

        assertThat(db.stockQuantity(product.getId())).isZero();
    }

    @Test
    void update_returns400AndKeepsTheQuantityWhenItIsNegative() throws Exception {
        mvc.perform(put("/api/stocks/{id}", product.getStock().getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"quantity": -3, "alertThreshold": 2}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());

        assertThat(db.stockQuantity(product.getId())).isEqualTo(5);
    }

    // ---------- delete ----------

    @Test
    void delete_returns409AndKeepsTheStock() throws Exception {
        mvc.perform(delete("/api/stocks/{id}", product.getStock().getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("set its quantity to 0")));

        assertThat(db.count("STOCKS")).isEqualTo(1);
    }
}
