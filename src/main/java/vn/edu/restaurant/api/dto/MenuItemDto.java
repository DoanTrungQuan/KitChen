package vn.edu.restaurant.api.dto;

import java.math.BigDecimal;

public record MenuItemDto(Long id, String name, String description, BigDecimal price,
                          String imageUrl, Long categoryId, String categoryName, boolean available) { }
