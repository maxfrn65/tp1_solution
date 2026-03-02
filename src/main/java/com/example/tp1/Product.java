package com.example.tp1;

import java.math.BigDecimal;

public record Product(
        String id,
        String name,
        BigDecimal price,
        Integer stock,
        String category
) {
}
