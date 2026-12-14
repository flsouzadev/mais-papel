package com.example.demo.repository;

import com.example.demo.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {
    @Query("SELECT DISTINCT c FROM Client c LEFT JOIN FETCH c.purchases p LEFT JOIN FETCH p.product")
    List<Client> findAllWithPurchasesAndProducts();    
}
