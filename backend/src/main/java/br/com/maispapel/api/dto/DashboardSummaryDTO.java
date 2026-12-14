package br.com.maispapel.api.dto;

import br.com.maispapel.api.domain.enums.ShippingMethod;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryDTO(
    long products,
    long clients,
    long finishedClients,
    BigDecimal totalSales,
    BigDecimal totalCommissions,
    List<ShippingMethodSummaryDTO> byShippingMethod
) {
    public record ShippingMethodSummaryDTO(
        ShippingMethod method,
        long totalClients,
        long pendingClients,
        long finishedClients,
        BigDecimal totalSales,
        BigDecimal totalCommissions
    ) {}
}
