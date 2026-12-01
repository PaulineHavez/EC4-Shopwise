package com.shopwise.app.entity;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "COMMAND_LINES")
public class CommandLine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "command_id", nullable = false)
    private Command command;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal productPrice;

    public CommandLine() {
    }

    /** The command may be null here: Command.addLine links both sides. */
    public CommandLine(UUID id, Command command, Product product, Integer quantity, BigDecimal productPrice) {
        this.id = id;
        this.command = command;
        this.product = Objects.requireNonNull(product, "Command line product is required");
        this.quantity = Objects.requireNonNull(quantity, "Command line quantity is required");
        this.productPrice = Objects.requireNonNull(productPrice, "Command line product price is required");
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Command getCommand() {
        return command;
    }

    public void setCommand(Command command) {
        this.command = command;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getProductPrice() {
        return productPrice;
    }

    public void setProductPrice(BigDecimal productPrice) {
        this.productPrice = productPrice;
    }

    @Override
    public String toString() {
        return "CommandLine [id=" + id + ", quantity=" + quantity + ", productPrice=" + productPrice + "]";
    }
}