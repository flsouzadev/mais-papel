package br.com.maispapel.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"app.seed-demo-data=false", "app.rate-limit.enabled=false"})
@AutoConfigureMockMvc
@Testcontainers
class PhaseOneApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldIsolateProductsByOwnerAndSupportSearchAndPagination() throws Exception {
        String tokenA = register("produtor-a");
        String tokenB = register("produtor-b");

        String productId = createProduct(tokenA, "Caderno A5", "24.90");
        createProduct(tokenA, "Caneta Gel", "7.50");

        mockMvc.perform(get("/api/v1/products").header("Authorization", bearer(tokenB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/products/{id}", productId).header("Authorization", bearer(tokenB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/products/{id}", productId)
                        .header("Authorization", bearer(tokenB))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Hack", "price", new BigDecimal("1.00")))))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/products/{id}", productId)
                        .header("Authorization", bearer(tokenB)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "name")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/products")
                        .param("search", "caneta")
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Caneta Gel"));

        mockMvc.perform(put("/api/v1/products/{id}", productId)
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Caderno A4", "price", new BigDecimal("29.90")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Caderno A4"));

        mockMvc.perform(get("/api/v1/products/{id}", productId).header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(29.90));
    }

    @Test
    void shouldManageClientPurchasesAndShippingRules() throws Exception {
        String tokenA = register("cliente-a");
        String tokenB = register("cliente-b");

        String firstProductId = createProduct(tokenA, "Planner 2027", "49.90");

        Map<String, Object> betelWithoutDate = baseClient("BETEL", List.of(purchase(firstProductId, "49.90")));
        betelWithoutDate.put("deliveryDay", "MONDAY");

        mockMvc.perform(post("/api/v1/clients")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(betelWithoutDate)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Data de entrega é obrigatória para envio Betel"));

        Map<String, Object> correiosWithoutAddress = baseClient("CORREIOS", List.of(purchase(firstProductId, "49.90")));
        correiosWithoutAddress.put("shippingCost", new BigDecimal("15.00"));

        mockMvc.perform(post("/api/v1/clients")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(correiosWithoutAddress)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Endereço é obrigatório para envio pelos Correios"));

        Map<String, Object> validBetel = baseClient("BETEL", List.of(purchase(firstProductId, "49.90")));
        validBetel.put("deliveryDay", "MONDAY");
        validBetel.put("deliveryDate", LocalDate.now().plusDays(2).toString());

        MvcResult created = mockMvc.perform(post("/api/v1/clients")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(validBetel)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.purchases[0].productName").value("Planner 2027"))
                .andReturn();

        String clientId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/clients/{id}", clientId).header("Authorization", bearer(tokenB)))
                .andExpect(status().isNotFound());

        String secondProductId = createProduct(tokenA, "Agenda 2026", "39.90");

        Map<String, Object> updated = baseClient("BETEL", List.of(purchase(secondProductId, "39.90")));
        updated.put("deliveryDay", "TUESDAY");
        updated.put("deliveryDate", LocalDate.now().plusDays(3).toString());

        mockMvc.perform(put("/api/v1/clients/{id}", clientId)
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(updated)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchases.length()").value(1))
                .andExpect(jsonPath("$.purchases[0].productName").value("Agenda 2026"));

        mockMvc.perform(put("/api/v1/products/{id}", secondProductId)
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Agenda 2027", "price", new BigDecimal("44.90")))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/clients/{id}", clientId).header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchases[0].productName").value("Agenda 2026"));

        mockMvc.perform(delete("/api/v1/products/{id}", secondProductId)
                        .header("Authorization", bearer(tokenA)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/clients/{id}", clientId).header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchases[0].productName").value("Agenda 2026"))
                .andExpect(jsonPath("$.purchases[0].productId").value(nullValue()));

        String thirdProductId = createProduct(tokenA, "Fita Decorativa", "12.00");
        Map<String, Object> correios = baseClient("CORREIOS", List.of(purchase(thirdProductId, "12.00")));
        correios.put("shippingCost", new BigDecimal("15.50"));
        correios.put("packageHeight", new BigDecimal("10.00"));
        correios.put("packageLength", new BigDecimal("20.00"));
        correios.put("packageWidth", new BigDecimal("15.00"));
        correios.put("packageWeight", new BigDecimal("1.20"));
        correios.put("address", Map.of(
                "street", "Rua Teste",
                "number", "123",
                "complement", "Apto 1",
                "neighborhood", "Centro",
                "city", "São Paulo",
                "state", "SP",
                "cep", "01001-000"
        ));

        mockMvc.perform(post("/api/v1/clients")
                        .header("Authorization", bearer(tokenA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(correios)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address.city").value("São Paulo"))
                .andExpect(jsonPath("$.packageHeight").value(10.00))
                .andExpect(jsonPath("$.packageLength").value(20.00))
                .andExpect(jsonPath("$.packageWidth").value(15.00))
                .andExpect(jsonPath("$.packageWeight").value(1.20));
    }

    private String register(String prefix) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@teste.local";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "senha123"))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String createProduct(String token, String name, String price) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "price", new BigDecimal(price)))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private Map<String, Object> baseClient(String shippingMethod, List<Map<String, Object>> purchases) {
        Map<String, Object> client = new HashMap<>();
        client.put("name", "Maria Silva");
        client.put("phone", "(11) 91234-5678");
        client.put("shippingMethod", shippingMethod);
        client.put("paymentReceived", false);
        client.put("productReady", false);
        client.put("labelGenerated", false);
        client.put("productPosted", false);
        client.put("trackingFinalized", false);
        client.put("purchases", purchases);
        return client;
    }

    private Map<String, Object> purchase(String productId, String price) {
        Map<String, Object> purchase = new HashMap<>();
        purchase.put("productId", productId);
        purchase.put("unitPrice", new BigDecimal(price));
        purchase.put("quantity", 1);
        purchase.put("observations", "Teste");
        return purchase;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
