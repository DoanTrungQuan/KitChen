package vn.edu.restaurant.api.dto;

import vn.edu.restaurant.domain.StaffRole;

public record StaffIdentityDto(String username, StaffRole role) { }
