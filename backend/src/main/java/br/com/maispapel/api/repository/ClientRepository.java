package br.com.maispapel.api.repository;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.repository.projection.ShippingMethodCountProjection;
import br.com.maispapel.api.repository.projection.ShippingMethodSalesProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<Client, UUID> {

    long countByOwnerId(UUID ownerId);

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

    @Query("""
            SELECT c.shippingMethod AS method,
                   COUNT(c) AS totalClients,
                   SUM(CASE WHEN c.paymentReceived = true
                             AND c.productReady = true
                             AND c.labelGenerated = true
                             AND c.productPosted = true
                             AND c.trackingFinalized = true
                        THEN 1 ELSE 0 END) AS finishedClients
            FROM Client c
            WHERE c.owner.id = :ownerId
            GROUP BY c.shippingMethod
            """)
    List<ShippingMethodCountProjection> countByShippingMethod(@Param("ownerId") UUID ownerId);

    @Query("""
            SELECT c.shippingMethod AS method,
                   COALESCE(SUM(p.unitPrice * p.quantity), 0) AS totalSales
            FROM Client c
            LEFT JOIN c.purchases p
            WHERE c.owner.id = :ownerId
            GROUP BY c.shippingMethod
            """)
    List<ShippingMethodSalesProjection> sumSalesByShippingMethod(@Param("ownerId") UUID ownerId);

    @Query("""
            SELECT DISTINCT c
            FROM Client c
            LEFT JOIN FETCH c.purchases p
            LEFT JOIN FETCH p.product
            WHERE c.owner.id = :ownerId
              AND c.createdAt >= :from
              AND c.createdAt < :toExclusive
            ORDER BY c.createdAt DESC
            """)
    List<Client> findForReport(@Param("ownerId") UUID ownerId,
                               @Param("from") Instant from,
                               @Param("toExclusive") Instant toExclusive);
}
