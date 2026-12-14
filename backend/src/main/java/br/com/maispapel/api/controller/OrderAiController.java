package br.com.maispapel.api.controller;

import br.com.maispapel.api.dto.AiOrderParseRequestDTO;
import br.com.maispapel.api.dto.ClientRequestDTO;
import br.com.maispapel.api.service.OrderAiService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "IA", description = "Interpretação de pedidos em texto livre")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/ai")
public class OrderAiController {

    private final OrderAiService orderAiService;

    public OrderAiController(OrderAiService orderAiService) {
        this.orderAiService = orderAiService;
    }

    @PostMapping("/parse-order")
    public ResponseEntity<ClientRequestDTO> parseOrder(@RequestBody @Valid AiOrderParseRequestDTO request) {
        ClientRequestDTO parsedClient = orderAiService.parseOrderText(request.message());
        return ResponseEntity.ok(parsedClient);
    }
}
