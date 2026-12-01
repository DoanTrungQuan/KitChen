package vn.edu.restaurant.api.dto;

import vn.edu.restaurant.domain.DishStatus;
import java.math.BigDecimal;

public record OrderItemDto(Long id, Long menuItemId, String name, BigDecimal unitPrice,
                           int quantity, BigDecimal lineTotal, DishStatus status) { }
