package com.example.demo.service;

import com.example.demo.dto.ClientRequestDTO;
import com.example.demo.dto.gemini.GeminiRequest;
import com.example.demo.dto.gemini.GeminiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

@Service
public class OrderAiService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    public OrderAiService(RestClient restClient, ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public ClientRequestDTO parseOrderText(String rawMessage) {
        String prompt = buildPrompt(rawMessage);
        GeminiRequest requestBody = GeminiRequest.of(prompt);

        try {
            GeminiResponse response = restClient.post()
                    .uri(apiUrl + "?key=" + apiKey)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(GeminiResponse.class);

            String jsonResult = response != null ? response.getFirstText() : "{}";
            return objectMapper.readValue(jsonResult, ClientRequestDTO.class);

        } catch (HttpStatusCodeException e) {
            // Imprime no console e na exceção exatamente o que o Google respondeu
            System.err.println("Erro retornado pelo Google: " + e.getResponseBodyAsString());
            throw new RuntimeException(
                    "Erro na API do Gemini (" + e.getStatusCode() + "): " + e.getResponseBodyAsString());
        } catch (Exception e) {
            throw new RuntimeException("Falha ao processar o pedido com a IA: " + e.getMessage(), e);
        }
    }

    private String buildPrompt(String userText) {
        return """
                Você é um assistente especializado em processamento de pedidos para papelaria.
                Extraia as informações do texto abaixo e responda APENAS um JSON válido compatível com o seguinte schema:
                {
                  "name": "Nome do cliente",
                  "phone": "Telefone com DDD",
                  "shippingMethod": "CORREIOS ou BETEL ou TATUI",
                  "shippingCost": 0.00,
                  "deliveryDay": null,
                  "deliveryDate": null,
                  "paymentReceived": false,
                  "productReady": false,
                  "labelGenerated": false,
                  "productPosted": false,
                  "trackingFinalized": false,
                  "address": {
                    "street": "Rua/Av",
                    "number": "Número",
                    "complement": "Apto/Bloco ou null",
                    "neighborhood": "Bairro",
                    "city": "Cidade",
                    "state": "UF (ex: SP)",
                    "cep": "00000-000"
                  },
                  "purchases": [
                    {
                      "productId": null,
                      "unitPrice": 0.00,
                      "quantity": 1,
                      "observations": "Detalhes do item pedido"
                    }
                  ]
                }

                Regras estritas:
                1. 'shippingMethod' deve ser EXATAMENTE 'CORREIOS', 'BETEL' ou 'TATUI'. Se não especificado, use 'CORREIOS'[cite: 1].
                2. Não inclua Markdown, backticks (```json) ou texto antes/depois. Apenas o JSON puro.
                3. Se algum campo de endereço não for mencionado, retorne null[cite: 1].

                Texto do pedido:
                \"%s\"
                """
                .formatted(userText);
    }
}