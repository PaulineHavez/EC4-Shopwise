package com.shopwise.app.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "MERCHANTS")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 300)
    private String headquarters_address;

    @Column(length = 100, unique = true)
    private String siret_number;

    @OneToMany(mappedBy = "merchant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Product> products = new ArrayList<>();

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name="user_id", nullable = false)
    private User user;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Merchant() {	}

    public Merchant(UUID id, String siret_number, String headquarters_address, User user ) {
        super();
        this.id = id;
        this.siret_number = siret_number;
        this.headquarters_address = Objects.requireNonNull(headquarters_address, "Merchant headquarters address is required");
        this.user = Objects.requireNonNull(user, "Merchant user is required");
    }

    public String getHeadquartersAddress() {
        return headquarters_address;
    }

    public void setHeadquartersAddress(String headquarters_address) {
        this.headquarters_address = headquarters_address;
    }

    public String getSiretNumber() {
        return siret_number;
    }

    public void setSiretNumber(String siret_number) {
        this.siret_number = siret_number;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    @Override
    public String toString() {
        return "Product [id=" + id + ", siret number=" + siret_number + ", headquarters address=" + headquarters_address +", user=" + user +"]";
    }

}
