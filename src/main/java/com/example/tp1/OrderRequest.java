package com.example.tp1;

import java.util.List;

public record OrderRequest(
        List<String> productIds,
        String customerId
) {
}
