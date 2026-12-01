package vn.edu.restaurant.api.dto;

import java.util.List;

public record MenuCategoryDto(Long id, String name, String description, List<MenuItemDto> items) { }
