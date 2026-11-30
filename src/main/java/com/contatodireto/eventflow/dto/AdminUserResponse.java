package com.contatodireto.eventflow.dto;

import com.contatodireto.eventflow.Enum.Role;

public record AdminUserResponse(Long id, String name, String email, Role role, boolean banned) {
}
