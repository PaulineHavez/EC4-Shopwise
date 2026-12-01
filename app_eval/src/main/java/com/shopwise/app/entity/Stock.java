package com.shopwise.app.entity;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "STOCKS")
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(nullable = false)
    private Integer alertThreshold = 0;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    public Stock() {
    }

    /** The product may be null here: Product.setStock links both sides. */
    public Stock(UUID id, Product product, Integer quantity, Integer alertThreshold, LocalDateTime updatedAt) {
        this.id = id;
        this.product = product;
        this.quantity = Objects.requireNonNull(quantity, "Stock quantity is required");
        this.alertThreshold = Objects.requireNonNull(alertThreshold, "Stock alert threshold is required");
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public Integer getAlertThreshold() {
        return alertThreshold;
    }

    public void setAlertThreshold(Integer alertThreshold) {
        this.alertThreshold = alertThreshold;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "Stock [id=" + id + ", quantity=" + quantity + ", alertThreshold=" + alertThreshold + ", updatedAt="
                + updatedAt + "]";
    }
}