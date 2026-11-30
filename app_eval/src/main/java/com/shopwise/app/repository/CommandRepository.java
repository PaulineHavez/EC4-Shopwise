package com.shopwise.app.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.shopwise.app.entity.Command;

@Repository
public interface CommandRepository extends JpaRepository<Command, UUID> {

}
