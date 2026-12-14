package br.com.maispapel.api.repository.projection;

import br.com.maispapel.api.domain.enums.ShippingMethod;

import java.math.BigDecimal;

public interface ShippingMethodSalesProjection {
    ShippingMethod getMethod();

    BigDecimal getTotalSales();
}
