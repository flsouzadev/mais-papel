package br.com.maispapel.api.controller;

import br.com.maispapel.api.domain.User;
import br.com.maispapel.api.dto.PageResponse;
import br.com.maispapel.api.dto.ProductRequestDTO;
import br.com.maispapel.api.dto.ProductResponseDTO;
import br.com.maispapel.api.service.ProductService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Tag(name = "Produtos", description = "Cadastro e manutenção de produtos")
@SecurityRequirement(name = "bearerAuth")
@Validated
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> create(@RequestBody @Valid ProductRequestDTO dto,
                                                     @AuthenticationPrincipal User currentUser) {
        ProductResponseDTO created = productService.create(dto, currentUser.getId());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> update(@PathVariable UUID id,
                                                     @RequestBody @Valid ProductRequestDTO dto,
                                                     @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(productService.update(id, dto, currentUser.getId()));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProductResponseDTO>> findAll(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "name") String sort,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(productService.findAll(currentUser.getId(), page, size, sort, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> findById(@PathVariable UUID id,
                                                       @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(productService.findById(id, currentUser.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @AuthenticationPrincipal User currentUser) {
        productService.delete(id, currentUser.getId());
        return ResponseEntity.noContent().build();
    }
}
