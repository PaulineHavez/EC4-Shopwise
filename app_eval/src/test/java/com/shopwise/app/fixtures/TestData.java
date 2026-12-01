package com.shopwise.app.fixtures;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.shopwise.app.dto.request.CreateCommandLineItem;
import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.CreateProductRequest;
import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.LoginRequest;
import com.shopwise.app.dto.request.RegisterRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.request.UpdateProductRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.entity.Command;
import com.shopwise.app.entity.CommandLine;
import com.shopwise.app.entity.Merchant;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
import com.shopwise.app.entity.User;

/**
 * Complete test data sets for the unit tests.
 * Every object is built with all its mandatory attributes and consistent relations,
 * so a test only changes the attribute it is checking.
 */
public final class TestData {

    public static final String CUSTOMER_EMAIL = "jane.doe@shopwise.com";
    public static final String MERCHANT_EMAIL = "john.smith@shopwise.com";
    public static final String RAW_PASSWORD = "password123";
    public static final String HASHED_PASSWORD = "$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5BWX4Z3Lq4uWj2m9xX1ZgQGx5yP2e";
    public static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 15, 10, 0);
    public static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 1, 20, 14, 30);

    private TestData() {
    }

    // ---------- entities ----------

    public static User customer() {
        return new User(UUID.randomUUID(), "Jane", "Doe", CUSTOMER_EMAIL, "0601020304",
                HASHED_PASSWORD, User.Role.CUSTOMER, 0, CREATED_AT, UPDATED_AT);
    }

    public static User merchantUser() {
        return new User(UUID.randomUUID(), "John", "Smith", MERCHANT_EMAIL, "0605060708",
                HASHED_PASSWORD, User.Role.MERCHANT, 0, CREATED_AT, UPDATED_AT);
    }

    public static Merchant merchant() {
        return merchant(merchantUser(), "12345678900011");
    }

    public static Merchant merchant(User user, String siret) {
        return new Merchant(UUID.randomUUID(), siret, "1 rue de la Paix, 75002 Paris", user);
    }

    /** An available product of the given merchant, with a stock of 10 units. */
    public static Product product(Merchant merchant) {
        return product(merchant, "Shampoo", "12.50", Product.Status.DISPONIBLE, 10);
    }

    public static Product product(Merchant merchant, String name, String price, Product.Status status, int quantity) {
        Product product = new Product(UUID.randomUUID(), name, name + " – 250 ml", new BigDecimal(price),
                status, CREATED_AT, UPDATED_AT);
        product.setMerchant(merchant);
        product.setStock(stock(quantity));
        return product;
    }

    /** A stock not yet linked to a product (Product.setStock links both sides). */
    public static Stock stock(int quantity) {
        return new Stock(UUID.randomUUID(), null, quantity, 2, UPDATED_AT);
    }

    /** A sale of one line (quantity x product price) made by the product's merchant. */
    public static Command command(User customer, Product product, int quantity) {
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        Command command = new Command(UUID.randomUUID(), CREATED_AT, total, customer, product.getMerchant());
        command.addLine(new CommandLine(UUID.randomUUID(), null, product, quantity, product.getPrice()));
        return command;
    }

    // ---------- requests ----------

    public static RegisterRequest registerRequest() {
        return new RegisterRequest("Jane", "Doe", CUSTOMER_EMAIL, RAW_PASSWORD);
    }

    public static LoginRequest loginRequest() {
        return new LoginRequest(MERCHANT_EMAIL, RAW_PASSWORD);
    }

    public static CreateProductRequest createProductRequest() {
        CreateProductRequest request = new CreateProductRequest();
        request.setName("Shampoo");
        request.setDescription("Shampoo – 250 ml");
        request.setPrice(new BigDecimal("12.50"));
        request.setStatus(Product.Status.DISPONIBLE);
        request.setStock(10);
        return request;
    }

    /** What ProductMapper.toEntity produces from the request (no id, merchant or stock yet). */
    public static Product mappedProduct(CreateProductRequest request) {
        Product product = new Product();
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStatus(request.getStatus());
        return product;
    }

    public static UpdateProductRequest updateProductRequest() {
        UpdateProductRequest request = new UpdateProductRequest();
        request.setName("Shampoo XL");
        request.setDescription("Shampoo – 500 ml");
        request.setPrice(new BigDecimal("19.90"));
        request.setStatus(Product.Status.DISPONIBLE);
        return request;
    }

    public static CreateStockRequest createStockRequest(UUID productId) {
        CreateStockRequest request = new CreateStockRequest();
        request.setProductId(productId);
        request.setQuantity(5);
        request.setAlertThreshold(2);
        return request;
    }

    /** What StockMapper.toEntity produces from the request (no id or product yet). */
    public static Stock mappedStock(CreateStockRequest request) {
        Stock stock = new Stock();
        stock.setQuantity(request.getQuantity());
        stock.setAlertThreshold(request.getAlertThreshold());
        return stock;
    }

    public static UpdateStockRequest updateStockRequest() {
        UpdateStockRequest request = new UpdateStockRequest();
        request.setQuantity(0);
        request.setAlertThreshold(3);
        return request;
    }

    public static CreateCommandLineItem line(Product product, int quantity) {
        CreateCommandLineItem item = new CreateCommandLineItem();
        item.setProductId(product.getId());
        item.setQuantity(quantity);
        return item;
    }

    public static CreateCommandRequest createCommandRequest(User customer, CreateCommandLineItem... lines) {
        CreateCommandRequest request = new CreateCommandRequest();
        request.setUserId(customer.getId());
        request.setLines(List.of(lines));
        return request;
    }

    public static UpdateCommandRequest updateCommandRequest() {
        UpdateCommandRequest request = new UpdateCommandRequest();
        request.setTotal(new BigDecimal("42.00"));
        return request;
    }
}
