package com.example.tp1;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record Order(
        String orderId,
        String customerId,
        List<String> productIds,
        BigDecimal totalPrice,
        Boolean discountApplied,
        LocalDateTime createdAt,
        OrderStatus status
) {
}
