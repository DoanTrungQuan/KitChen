package vn.edu.restaurant.api.dto;

import java.util.List;

public record CreateOrderRequest(Integer tableNumber, String customerName, List<OrderItemRequest> items) { }
