package vn.edu.restaurant.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyRevenueDto(LocalDate date, long paidOrderCount, BigDecimal revenue) { }
