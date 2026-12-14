package br.com.maispapel.api.controller;

import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.dto.ClientRequestDTO;
import br.com.maispapel.api.dto.ClientResponseDTO;
import br.com.maispapel.api.dto.ClientStatusUpdateDTO;
import br.com.maispapel.api.service.ClientService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Clientes", description = "Cadastro de clientes, compras e status de envio")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @PostMapping
    public ResponseEntity<ClientResponseDTO> create(@RequestBody @Valid ClientRequestDTO dto,
                                                    @AuthenticationPrincipal User currentUser) {
        ClientResponseDTO created = clientService.create(dto, currentUser.getId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClientResponseDTO> update(@PathVariable UUID id,
                                                    @RequestBody @Valid ClientRequestDTO dto,
                                                    @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(clientService.update(id, dto, currentUser.getId()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ClientResponseDTO> updateStatus(@PathVariable UUID id,
                                                          @RequestBody @Valid ClientStatusUpdateDTO dto,
                                                          @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(clientService.updateStatus(id, dto, currentUser.getId()));
    }

    @GetMapping
    public ResponseEntity<List<ClientResponseDTO>> findAll(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(clientService.findAll(currentUser.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClientResponseDTO> findById(@PathVariable UUID id,
                                                      @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(clientService.findById(id, currentUser.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @AuthenticationPrincipal User currentUser) {
        clientService.delete(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }
}
