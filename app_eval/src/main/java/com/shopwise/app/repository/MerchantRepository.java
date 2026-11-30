package com.shopwise.app.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.shopwise.app.entity.Merchant;

@Repository
public interface MerchantRepository extends JpaRepository<Merchant, UUID> {

    /** Merchant profile of the user with this email (the logged-in user). */
    Optional<Merchant> findByUserEmail(String email);

}
