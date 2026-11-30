package com.shopwise.app.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "MERCHANTS")
public class Merchant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String headquarters_adress;

    @Column(length = 100, unique = true)
    private String siret_number;

    @OneToMany(mappedBy = "merchant", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Product> products = new ArrayList<>();

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name="user_id", nullable = false)
    private User user;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Merchant() {	}

    public Merchant(Long id, String siret_number, String headquarters_adress, User user ) {
        super();
        this.id = id;
        this.siret_number = siret_number;
        this.headquarters_adress = headquarters_adress;
        this.user = user;
    }

    @Override
    public String toString() {
        return "Product [id=" + id + ", siret number=" + siret_number + ", headquarters adress=" + headquarters_adress +", user=" + user +"]";
    }

}
