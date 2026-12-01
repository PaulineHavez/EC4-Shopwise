package com.shopwise.app.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.support.IntegrationTest;

/** /api/products: public catalogue, product management by merchants, database state. */
class ProductApiIT extends IntegrationTest {

    private static final String MERCHANT_EMAIL = "john.smith@shopwise.com";
    private static final String CUSTOMER_EMAIL = "jane.doe@shopwise.com";

    private static final String NEW_PRODUCT = """
            {"name": "Gourde souple", "description": "Gourde 500 ml", "price": 19.90,
             "status": "DISPONIBLE", "stock": 10}
            """;

    @Autowired private ProductRepository productRepository;

    private Merchant merchant;

    @BeforeEach
    void givenAMerchantAndACustomer() {
        merchant = db.merchant(MERCHANT_EMAIL, "12345678900011");
        db.customer(CUSTOMER_EMAIL);
    }

    // ---------- read (public) ----------

    @Test
    void getAll_isPublicAndReturnsTheProductsStoredInDatabase() throws Exception {
        db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);
        db.product(merchant, "Lampe frontale", "34.50", Product.Status.INDISPONIBLE, 0);

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Chaussures running", "Lampe frontale")))
                .andExpect(jsonPath("$[*].merchantId", containsInAnyOrder(
                        merchant.getId().toString(), merchant.getId().toString())));
    }

    @Test
    void getById_returnsEveryFieldOfTheProduct() throws Exception {
        Product product = db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);

        mvc.perform(get("/api/products/{id}", product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(product.getId().toString()))
                .andExpect(jsonPath("$.name").value("Chaussures running"))
                .andExpect(jsonPath("$.description").value("Chaussures running – description"))
                .andExpect(jsonPath("$.price").value(111.90))
                .andExpect(jsonPath("$.status").value("DISPONIBLE"))
                .andExpect(jsonPath("$.stock").value(5))
                .andExpect(jsonPath("$.merchantId").value(merchant.getId().toString()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void getById_returns404WhenProductDoesNotExist() throws Exception {
        UUID unknown = UUID.randomUUID();

        mvc.perform(get("/api/products/{id}", unknown))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message", containsString(unknown.toString())))
                .andExpect(jsonPath("$.path").value("/api/products/" + unknown));
    }

    @Test
    void getById_returns400WhenIdIsNotAUuid() throws Exception {
        mvc.perform(get("/api/products/{id}", "42"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("expected UUID")));
    }

    // ---------- create ----------

    @Test
    void create_returns201AndStoresTheProductWithItsStockForTheLoggedInMerchant() throws Exception {
        String body = mvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Gourde souple"))
                .andExpect(jsonPath("$.stock").value(10))
                .andExpect(jsonPath("$.merchantId").value(merchant.getId().toString()))
                .andReturn().getResponse().getContentAsString();

        UUID id = UUID.fromString(JsonPath.read(body, "$.id"));
        assertThat(productRepository.existsById(id)).isTrue();
        assertThat(db.stockQuantity(id)).isEqualTo(10);
    }

    @Test
    void create_returns400AndStoresNothingWhenNameIsMissing() throws Exception {
        mvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"description": "Gourde 500 ml", "price": -1, "stock": 10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Product name is required"))
                .andExpect(jsonPath("$.fieldErrors.price").value("Price must be greater than 0"));

        assertThat(db.count("PRODUCTS")).isZero();
    }

    @Test
    void create_returns401WithoutToken() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isUnauthorized());

        assertThat(db.count("PRODUCTS")).isZero();
    }

    @Test
    void create_returns403ForACustomer() throws Exception {
        mvc.perform(post("/api/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(CUSTOMER_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("Access denied")));

        assertThat(db.count("PRODUCTS")).isZero();
    }

    // ---------- update ----------

    @Test
    void update_returns200AndUpdatesTheDatabase() throws Exception {
        Product product = db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);

        mvc.perform(put("/api/products/{id}", product.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name": "Chaussures trail", "description": "Pour la montagne",
                                 "price": 129.00, "status": "INDISPONIBLE"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Chaussures trail"))
                .andExpect(jsonPath("$.status").value("INDISPONIBLE"));

        Product saved = productRepository.findById(product.getId()).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Chaussures trail");
        assertThat(saved.getPrice()).isEqualByComparingTo("129.00");
        assertThat(saved.getStatus()).isEqualTo(Product.Status.INDISPONIBLE);
    }

    // ---------- delete ----------

    @Test
    void delete_returns204AndRemovesTheProductAndItsStock() throws Exception {
        Product product = db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);

        mvc.perform(delete("/api/products/{id}", product.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL)))
                .andExpect(status().isNoContent());

        assertThat(db.count("PRODUCTS")).isZero();
        assertThat(db.count("STOCKS")).isZero();
    }

    @Test
    void delete_returns409AndKeepsTheProductWhenItWasAlreadySold() throws Exception {
        Product product = db.product(merchant, "Chaussures running", "111.90", Product.Status.DISPONIBLE, 5);
        db.sale(db.customer("buyer@shopwise.com"), product, 1, LocalDateTime.of(2026, 1, 15, 10, 0));

        mvc.perform(delete("/api/products/{id}", product.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(MERCHANT_EMAIL)))
                .andExpect(status().isConflict());

        assertThat(productRepository.existsById(product.getId())).isTrue();
        assertThat(db.count("COMMAND_LINES")).isEqualTo(1);
    }
}
