package vn.edu.restaurant.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RevenueReportDto(LocalDate from, LocalDate to, long paidOrderCount,
                               BigDecimal totalRevenue, BigDecimal averageOrderValue,
                               List<DailyRevenueDto> daily) { }
