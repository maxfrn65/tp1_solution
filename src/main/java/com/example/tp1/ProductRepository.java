package com.example.tp1;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class ProductRepository {

    private final Map<String, Product> products;
    private final Duration delay;
    private final double randomErrorRate;
    private final Set<String> failingIds;

    public ProductRepository() {
        this(Duration.ofMillis(100));
    }

    public ProductRepository(Duration delay) {
        this(delay, 0.0d, Set.of());
    }

    public ProductRepository(Duration delay, double randomErrorRate) {
        this(delay, randomErrorRate, Set.of());
    }

    public ProductRepository(Duration delay, double randomErrorRate, Set<String> failingIds) {
        this.delay = delay;
        this.randomErrorRate = randomErrorRate;
        this.failingIds = failingIds == null ? Set.of() : Set.copyOf(failingIds);
        this.products = new LinkedHashMap<>();
        products.put("PROD001", new Product("PROD001", "Laptop", new BigDecimal("1000.00"), 5, "TECH"));
        products.put("PROD002", new Product("PROD002", "Mouse", new BigDecimal("50.00"), 20, "TECH"));
        products.put("PROD003", new Product("PROD003", "Book", new BigDecimal("30.00"), 0, "LIBRARY"));
        products.put("PROD004", new Product("PROD004", "Chair", new BigDecimal("120.00"), 4, "HOME"));
        products.put("PROD005", new Product("PROD005", "Bottle", new BigDecimal("10.00"), 50, "HOME"));
    }

    public Mono<Product> findById(String id) {
        if (id == null || id.isBlank()) {
            return Mono.empty();
        }

        return Mono.delay(delay)
                .flatMap(ignored -> {
                    if (shouldFail(id)) {
                        return Mono.error(new RuntimeException("Repository error for " + id));
                    }
                    Product product = products.get(id);
                    return product == null ? Mono.empty() : Mono.just(product);
                });
    }

    public Flux<Product> findByIds(List<String> ids) {
        if (ids == null) {
            return Flux.empty();
        }

        return Flux.fromIterable(ids)
                .filter(Objects::nonNull)
                .flatMap(this::findById);
    }

    public Mono<Integer> getStock(String productId) {
        return findById(productId)
                .map(Product::stock)
                .defaultIfEmpty(0);
    }

    private boolean shouldFail(String id) {
        if (failingIds.contains(id)) {
            return true;
        }
        if (randomErrorRate <= 0) {
            return false;
        }
        return ThreadLocalRandom.current().nextDouble() < randomErrorRate;
    }
}
