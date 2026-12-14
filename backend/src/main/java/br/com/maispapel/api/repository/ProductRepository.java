package br.com.maispapel.api.repository; // Ajuste para o seu pacote

import br.com.maispapel.api.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    // O JpaRepository já te entrega findAll(), findById(), save(), deleteById() de graça!
}