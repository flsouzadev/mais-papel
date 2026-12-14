package br.com.maispapel.api.service;

import br.com.maispapel.api.domain.enums.ShippingMethod;
import br.com.maispapel.api.dto.DashboardSummaryDTO;
import br.com.maispapel.api.repository.ClientRepository;
import br.com.maispapel.api.repository.ProductRepository;
import br.com.maispapel.api.repository.PurchaseRepository;
import br.com.maispapel.api.repository.projection.ShippingMethodCountProjection;
import br.com.maispapel.api.repository.projection.ShippingMethodSalesProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private final ProductRepository productRepository;
    private final ClientRepository clientRepository;
    private final PurchaseRepository purchaseRepository;
    private final CommissionService commissionService;

    public DashboardService(ProductRepository productRepository,
                            ClientRepository clientRepository,
                            PurchaseRepository purchaseRepository,
                            CommissionService commissionService) {
        this.productRepository = productRepository;
        this.clientRepository = clientRepository;
        this.purchaseRepository = purchaseRepository;
        this.commissionService = commissionService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDTO summary(UUID ownerId) {
        long products = productRepository.countByOwnerId(ownerId);
        long clients = clientRepository.countByOwnerId(ownerId);

        BigDecimal totalSales = purchaseRepository.sumSalesByOwner(ownerId);
        if (totalSales == null) {
            totalSales = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        Map<ShippingMethod, Long> totalByMethod = new EnumMap<>(ShippingMethod.class);
        Map<ShippingMethod, Long> finishedByMethod = new EnumMap<>(ShippingMethod.class);
        for (ShippingMethodCountProjection projection : clientRepository.countByShippingMethod(ownerId)) {
            totalByMethod.put(projection.getMethod(), projection.getTotalClients());
            finishedByMethod.put(projection.getMethod(), projection.getFinishedClients());
        }

        Map<ShippingMethod, BigDecimal> salesByMethod = new EnumMap<>(ShippingMethod.class);
        for (ShippingMethodSalesProjection projection : clientRepository.sumSalesByShippingMethod(ownerId)) {
            salesByMethod.put(projection.getMethod(), projection.getTotalSales());
        }

        List<DashboardSummaryDTO.ShippingMethodSummaryDTO> byMethod = Arrays.stream(ShippingMethod.values())
                .map(method -> {
                    long total = totalByMethod.getOrDefault(method, 0L);
                    long finished = finishedByMethod.getOrDefault(method, 0L);
                    BigDecimal methodSales = salesByMethod.get(method);
                    if (methodSales == null) {
                        methodSales = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                    }
                    return new DashboardSummaryDTO.ShippingMethodSummaryDTO(
                            method,
                            total,
                            total - finished,
                            finished,
                            methodSales,
                            commissionService.calculateCommission(methodSales)
                    );
                })
                .toList();

        long finishedClients = byMethod.stream()
                .mapToLong(DashboardSummaryDTO.ShippingMethodSummaryDTO::finishedClients)
                .sum();

        return new DashboardSummaryDTO(
                products,
                clients,
                finishedClients,
                totalSales,
                commissionService.calculateCommission(totalSales),
                byMethod
        );
    }
}
