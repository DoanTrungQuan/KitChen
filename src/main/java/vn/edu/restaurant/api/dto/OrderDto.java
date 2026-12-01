package vn.edu.restaurant.api.dto;

import vn.edu.restaurant.domain.OrderStatus;
import vn.edu.restaurant.domain.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(Long id, String trackingCode, int tableNumber, String customerName,
                       OrderStatus status, BigDecimal totalAmount, Instant createdAt,
                       Instant updatedAt, List<OrderItemDto> items, PaymentMethod paymentMethod, Instant paidAt) { }
