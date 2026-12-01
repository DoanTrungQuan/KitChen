package vn.edu.restaurant.api.dto;

import vn.edu.restaurant.domain.OrderStatus;
import vn.edu.restaurant.domain.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record InvoiceDto(String invoiceNumber, Long orderId, String trackingCode, int tableNumber,
                         String customerName, List<OrderItemDto> items, BigDecimal totalAmount,
                         OrderStatus status, PaymentMethod paymentMethod, Instant paidAt) { }
