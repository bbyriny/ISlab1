package org.bbyriny.backend.dto;

import org.bbyriny.backend.entity.Role;

public record UserInfo(Long id, String username, Role role) {}
