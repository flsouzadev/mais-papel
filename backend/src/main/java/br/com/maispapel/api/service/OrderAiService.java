package br.com.maispapel.api.service;

import br.com.maispapel.api.dto.ClientRequestDTO;
import br.com.maispapel.api.dto.gemini.GeminiRequest;
import br.com.maispapel.api.dto.gemini.GeminiResponse;
import br.com.maispapel.api.exception.ExternalServiceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;

@Service
public class OrderAiService {

    private static final Logger log = LoggerFactory.getLogger(OrderAiService.class);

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
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalServiceException(
                    "Integração com IA não configurada. Defina GEMINI_API_KEY para usar este recurso.",
                    null
            );
        }

        GeminiRequest requestBody = GeminiRequest.of(buildPrompt(rawMessage));

        try {
            GeminiResponse response = restClient.post()
                    .uri(apiUrl)
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(GeminiResponse.class);

            String jsonResult = response != null ? response.getFirstText() : null;
            if (jsonResult == null || jsonResult.isBlank()) {
                throw new ExternalServiceException("A API do Gemini retornou uma resposta vazia", null);
            }
            return objectMapper.readValue(jsonResult, ClientRequestDTO.class);

        } catch (HttpStatusCodeException ex) {
            // Não logamos o corpo do erro nem a mensagem do usuário (podem conter dados pessoais).
            log.warn("Gemini retornou status {}", ex.getStatusCode());
            throw new ExternalServiceException("Falha na API do Gemini", ex);
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Falha ao processar pedido com IA: {}", ex.getMessage());
            throw new ExternalServiceException("Falha ao processar o pedido com a IA", ex);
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
                  "packageHeight": null,
                  "packageLength": null,
                  "packageWidth": null,
                  "packageWeight": null,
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
                1. 'shippingMethod' deve ser EXATAMENTE 'CORREIOS', 'BETEL' ou 'TATUI'. Se não especificado, use 'CORREIOS'.
                2. 'deliveryDay' deve ser 'MONDAY', 'TUESDAY' ou 'WEDNESDAY' quando o método for BETEL; caso contrário, null.
                3. Não inclua Markdown, backticks (```json) ou texto antes/depois. Apenas o JSON puro.
                4. Se algum campo de endereço não for mencionado, retorne null.

                Texto do pedido:
                "%s"
                """
                .formatted(userText);
    }
}
