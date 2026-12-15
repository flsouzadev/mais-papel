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

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"app.seed-demo-data=false", "app.rate-limit.enabled=false"})
@AutoConfigureMockMvc
@Testcontainers
class PhaseTwoApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldEnforceStatusPipelineAndOptimisticLocking() throws Exception {
        String token = register("status");
        String productId = createProduct(token, "Caderno Status", "24.90");
        String clientId = createClient(token, clientPayload("BETEL", List.of(purchase(productId, "24.90")), false));

        Map<String, Object> firstStep = statusPayload(0, true, false, false, false, false);
        mockMvc.perform(patch("/api/v1/clients/{id}/status", clientId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(firstStep)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentReceived").value(true))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.createdAt").exists());

        // Versão antiga: conflito
        mockMvc.perform(patch("/api/v1/clients/{id}/status", clientId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(firstStep)))
                .andExpect(status().isConflict());

        // Salto de etapa: inválido
        mockMvc.perform(patch("/api/v1/clients/{id}/status", clientId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(statusPayload(1, true, false, true, false, false))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("As etapas devem ser concluídas em ordem"));

        // Pipeline completo
        mockMvc.perform(patch("/api/v1/clients/{id}/status", clientId)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(statusPayload(1, true, true, true, true, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.trackingFinalized").value(true));

        mockMvc.perform(get("/api/v1/clients/{id}", clientId).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.trackingFinalized").value(true));
    }

    @Test
    void shouldReturnDashboardSummaryScopedByOwner() throws Exception {
        String tokenA = register("dashboard-a");
        String tokenB = register("dashboard-b");

        String product1 = createProduct(tokenA, "Caderno Dashboard", "24.90");
        String product2 = createProduct(tokenA, "Caneta Dashboard", "7.50");

        createClient(tokenA, clientPayload("BETEL", List.of(purchase(product1, "24.90", 2)), true));
        createClient(tokenA, clientPayload("BETEL", List.of(purchase(product2, "7.50", 1)), false));

        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", bearer(tokenA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products").value(2))
                .andExpect(jsonPath("$.clients").value(2))
                .andExpect(jsonPath("$.finishedClients").value(1))
                .andExpect(jsonPath("$.totalSales").value(closeTo(57.30, 0.001)))
                .andExpect(jsonPath("$.totalCommissions").value(closeTo(4.58, 0.001)))
                .andExpect(jsonPath("$.byShippingMethod[0].method").value("BETEL"))
                .andExpect(jsonPath("$.byShippingMethod[0].totalClients").value(2))
                .andExpect(jsonPath("$.byShippingMethod[0].pendingClients").value(1))
                .andExpect(jsonPath("$.byShippingMethod[0].finishedClients").value(1))
                .andExpect(jsonPath("$.byShippingMethod[0].totalSales").value(closeTo(57.30, 0.001)))
                .andExpect(jsonPath("$.byShippingMethod[0].totalCommissions").value(closeTo(4.58, 0.001)));

        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", bearer(tokenB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products").value(0))
                .andExpect(jsonPath("$.clients").value(0))
                .andExpect(jsonPath("$.totalSales").value(0))
                .andExpect(jsonPath("$.totalCommissions").value(0.0));
    }

    @Test
    void shouldGenerateReportsAndCsvByPeriod() throws Exception {
        String token = register("relatorio");
        String product1 = createProduct(token, "Planner Relatório", "24.90");
        String product2 = createProduct(token, "Caneta Relatório", "7.50");

        createClient(token, clientPayload("BETEL", List.of(purchase(product1, "24.90", 2)), true));
        createClient(token, clientPayload("BETEL", List.of(purchase(product2, "7.50", 1)), false));

        LocalDate from = LocalDate.now().minusDays(1);
        LocalDate to = LocalDate.now().plusDays(1);

        mockMvc.perform(get("/api/v1/reports")
                        .param("from", from.toString())
                        .param("to", to.toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value(from.toString()))
                .andExpect(jsonPath("$.to").value(to.toString()))
                .andExpect(jsonPath("$.summary.clients").value(2))
                .andExpect(jsonPath("$.summary.totalSales").value(closeTo(57.30, 0.001)))
                .andExpect(jsonPath("$.summary.totalCommissions").value(closeTo(4.58, 0.001)))
                .andExpect(jsonPath("$.byShippingMethod[0].method").value("BETEL"))
                .andExpect(jsonPath("$.byShippingMethod[0].clients").value(2))
                .andExpect(jsonPath("$.byShippingMethod[0].totalSales").value(closeTo(57.30, 0.001)))
                .andExpect(jsonPath("$.byShippingMethod[0].totalCommissions").value(closeTo(4.58, 0.001)))
                .andExpect(jsonPath("$.clients.length()").value(2));

        mockMvc.perform(get("/api/v1/reports/csv")
                        .param("from", from.toString())
                        .param("to", to.toString())
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.parseMediaType("text/csv")))
                .andExpect(content().string(containsString(
                        "Nome,Telefone,Método de Envio,Total,Comissão,Finalizado,Data de Cadastro")))
                .andExpect(content().string(containsString("\"Maria Silva\"")))
                .andExpect(content().string(containsString("49.80")))
                .andExpect(content().string(containsString("3.98")));
    }

    private Map<String, Object> statusPayload(long version,
                                              boolean paymentReceived,
                                              boolean productReady,
                                              boolean labelGenerated,
                                              boolean productPosted,
                                              boolean trackingFinalized) {
        Map<String, Object> body = new HashMap<>();
        body.put("version", version);
        body.put("paymentReceived", paymentReceived);
        body.put("productReady", productReady);
        body.put("labelGenerated", labelGenerated);
        body.put("productPosted", productPosted);
        body.put("trackingFinalized", trackingFinalized);
        return body;
    }

    private String createClient(String token, Map<String, Object> payload) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/clients")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private Map<String, Object> clientPayload(String shippingMethod,
                                              List<Map<String, Object>> purchases,
                                              boolean completed) {
        Map<String, Object> client = new HashMap<>();
        client.put("name", "Maria Silva");
        client.put("phone", "(11) 91234-5678");
        client.put("shippingMethod", shippingMethod);
        client.put("deliveryDay", "MONDAY");
        client.put("deliveryDate", LocalDate.now().plusDays(2).toString());
        client.put("paymentReceived", completed);
        client.put("productReady", completed);
        client.put("labelGenerated", completed);
        client.put("productPosted", completed);
        client.put("trackingFinalized", completed);
        client.put("purchases", purchases);
        return client;
    }

    private Map<String, Object> purchase(String productId, String price) {
        return purchase(productId, price, 1);
    }

    private Map<String, Object> purchase(String productId, String price, int quantity) {
        Map<String, Object> purchase = new HashMap<>();
        purchase.put("productId", productId);
        purchase.put("unitPrice", new BigDecimal(price));
        purchase.put("quantity", quantity);
        purchase.put("observations", "Teste");
        return purchase;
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

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
