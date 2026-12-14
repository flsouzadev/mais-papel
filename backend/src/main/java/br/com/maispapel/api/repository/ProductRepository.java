package br.com.maispapel.api.repository;

import br.com.maispapel.api.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    long countByOwnerId(UUID ownerId);

    Page<Product> findAllByOwnerId(UUID ownerId, Pageable pageable);

    Page<Product> findByNameContainingIgnoreCaseAndOwnerId(String name, UUID ownerId, Pageable pageable);

    Optional<Product> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}
