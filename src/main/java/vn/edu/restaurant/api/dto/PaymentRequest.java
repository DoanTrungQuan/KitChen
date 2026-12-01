package vn.edu.restaurant.api.dto;

import vn.edu.restaurant.domain.PaymentMethod;

public record PaymentRequest(PaymentMethod method) { }
