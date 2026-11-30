package com.shopwise.app.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "COMMANDS")
public class Command {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "merchant_id", nullable = false)
    private Merchant merchant;

    @OneToMany(mappedBy = "command", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CommandLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "command")
    private List<Transaction> transactions = new ArrayList<>();

    public Command() {
    }

    public Command(Long id, LocalDateTime createdAt, BigDecimal total, User user, Merchant merchant) {
        this.id = id;
        this.createdAt = createdAt;
        this.total = total;
        this.user = user;
        this.merchant = merchant;
    }

    public void addLine(CommandLine line) {
        lines.add(line);
        line.setCommand(this);
    }

    public void removeLine(CommandLine line) {
        lines.remove(line);
        line.setCommand(null);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Merchant getMerchant() {
        return merchant;
    }

    public void setMerchant(Merchant merchant) {
        this.merchant = merchant;
    }

    public List<CommandLine> getLines() {
        return lines;
    }

    public void setLines(List<CommandLine> lines) {
        this.lines = lines;
    }

    @Override
    public String toString() {
        return "Command [id=" + id + ", createdAt=" + createdAt + ", total=" + total + "]";
    }
}