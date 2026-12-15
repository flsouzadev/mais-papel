package br.com.maispapel.api.dto.auth;

import br.com.maispapel.api.domain.enums.Role;

import java.util.UUID;

public record MeResponseDTO(UUID id, String email, Role role) {}
