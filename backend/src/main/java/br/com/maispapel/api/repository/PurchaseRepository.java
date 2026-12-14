package br.com.maispapel.api.repository;

import br.com.maispapel.api.domain.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.UUID;

public interface PurchaseRepository extends JpaRepository<Purchase, UUID> {

    @Query("""
            SELECT COALESCE(SUM(p.unitPrice * p.quantity), 0)
            FROM Purchase p
            WHERE p.client.owner.id = :ownerId
            """)
    BigDecimal sumSalesByOwner(@Param("ownerId") UUID ownerId);
}
