package com.example.demo.controller;

import com.example.demo.dto.AiOrderParseRequestDTO;
import com.example.demo.dto.ClientRequestDTO;
import com.example.demo.service.OrderAiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class OrderAiController {

    private final OrderAiService OrderAiService;

    public OrderAiController(OrderAiService OrderAiService) {
        this.OrderAiService = OrderAiService;
    }

    @PostMapping("/parse-order")
    public ResponseEntity<ClientRequestDTO> parseOrder(@RequestBody @Valid AiOrderParseRequestDTO request) {
        ClientRequestDTO parsedClient = OrderAiService.parseOrderText(request.message());
        return ResponseEntity.ok(parsedClient);
    }
}