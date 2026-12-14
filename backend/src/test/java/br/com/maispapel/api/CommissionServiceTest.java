package br.com.maispapel.api;

import br.com.maispapel.api.domain.Client;
import br.com.maispapel.api.domain.Product;
import br.com.maispapel.api.domain.Purchase;
import br.com.maispapel.api.domain.enums.ShippingMethod;
import br.com.maispapel.api.service.CommissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommissionServiceTest {

    private CommissionService commissionService;

    @BeforeEach
    void setUp() {
        commissionService = new CommissionService();
    }

    @Test
    @DisplayName("Deve calcular 8% de comissão sobre os produtos ignorando o frete dos Correios")
    void shouldCalculateEightPercentCommissionExcludingShippingCost() {
        // Cenário:
        // Produto: R$ 50.00 x 2 = R$ 100.00
        // Frete Correios: R$ 30.00 (deve ser ignorado)
        // Comissão esperada: 8% de 100.00 = R$ 8.00

        Product product = new Product();
        product.setId(UUID.randomUUID());
        product.setName("Agenda Personalizada");
        product.setPrice(new BigDecimal("50.00"));

        Purchase purchase = new Purchase();
        purchase.setProduct(product);
        purchase.setUnitPrice(new BigDecimal("50.00"));
        purchase.setQuantity(2);

        Client client = new Client();
        client.setName("Maria Silva");
        client.setShippingMethod(ShippingMethod.CORREIOS);
        client.setShippingCost(new BigDecimal("30.00"));
        client.addPurchase(purchase);

        BigDecimal commission = commissionService.calculateCommission(client);

        assertEquals(new BigDecimal("8.00"), commission);
    }

    @Test
    @DisplayName("Deve retornar zero se o cliente não tiver compras")
    void shouldReturnZeroWhenClientHasNoPurchases() {
        Client client = new Client();
        client.setName("João");
        client.setShippingMethod(ShippingMethod.TATUI);

        BigDecimal commission = commissionService.calculateCommission(client);

        assertEquals(new BigDecimal("0.00"), commission);
    }
}