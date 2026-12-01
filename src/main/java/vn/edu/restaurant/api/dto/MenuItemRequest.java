package vn.edu.restaurant.api.dto;

import java.math.BigDecimal;

public record MenuItemRequest(String name, String description, BigDecimal price, String imageUrl, Long categoryId) { }
