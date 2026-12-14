package br.com.maispapel.api.repository.projection;

import br.com.maispapel.api.domain.enums.ShippingMethod;

public interface ShippingMethodCountProjection {
    ShippingMethod getMethod();

    long getTotalClients();

    long getFinishedClients();
}
