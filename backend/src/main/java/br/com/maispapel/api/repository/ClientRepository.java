package br.com.maispapel.api.repository;

import br.com.maispapel.api.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    @Query("""
            SELECT DISTINCT c
            FROM Client c
            LEFT JOIN FETCH c.purchases p
            LEFT JOIN FETCH p.product
            WHERE c.owner.id = :ownerId
            """)
    List<Client> findAllByOwnerIdWithPurchases(@Param("ownerId") UUID ownerId);

    @Query("""
            SELECT DISTINCT c
            FROM Client c
            LEFT JOIN FETCH c.purchases p
            LEFT JOIN FETCH p.product
            WHERE c.id = :id AND c.owner.id = :ownerId
            """)
    Optional<Client> findByIdAndOwnerIdWithPurchases(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);
}
