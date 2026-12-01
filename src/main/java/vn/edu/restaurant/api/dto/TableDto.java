package vn.edu.restaurant.api.dto;

import java.util.List;

public record TableDto(int tableNumber, String status, List<OrderDto> orders) { }
