package com.example.tp1;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class OrderService {

    private final ProductRepository productRepository;

    public OrderService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Mono<Order> processOrder(OrderRequest request) {
        return Mono.defer(() -> validateRequest(request)
                .thenMany(processProducts(request.productIds()))
                .collectList()
                .map(products -> buildCompletedOrder(request, products))
                .timeout(Duration.ofSeconds(5))
                .onErrorResume(ex -> Mono.just(buildFailedOrder(request, ex))));
    }

    private Mono<Void> validateRequest(OrderRequest request) {
        if (request == null) {
            return Mono.error(new InvalidOrderException("Request is null"));
        }
        if (request.customerId() == null || request.customerId().isBlank()) {
            return Mono.error(new InvalidOrderException("Customer ID is required"));
        }
        if (request.productIds() == null || request.productIds().isEmpty()) {
            return Mono.error(new InvalidOrderException("Product IDs are required"));
        }
        return Mono.empty();
    }

    private Flux<ProductWithPrice> processProducts(List<String> ids) {
        List<String> safeIds = ids.stream().filter(Objects::nonNull).toList();
        return Flux.fromIterable(safeIds)
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .take(100)
                .parallel()
                .runOn(Schedulers.parallel())
                .flatMap(id -> productRepository.findById(id)
                        .onErrorResume(ex -> Mono.empty()))
                .sequential()
                .filter(product -> product.stock() > 0)
                .map(this::toProductWithPrice);
    }

    private ProductWithPrice toProductWithPrice(Product product) {
        int discount = "ELECTRONIQUE".equalsIgnoreCase(product.category()) ? 10 : 5;
        BigDecimal multiplier = BigDecimal.ONE.subtract(BigDecimal.valueOf(discount).movePointLeft(2));
        BigDecimal finalPrice = product.price().multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
        return new ProductWithPrice(product, product.price(), discount, finalPrice);
    }

    private Order buildCompletedOrder(OrderRequest request, List<ProductWithPrice> products) {
        BigDecimal total = products.stream()
                .map(ProductWithPrice::finalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean discountApplied = products.stream().anyMatch(p -> p.discountPercentage() > 0);
        List<String> productIds = request.productIds().stream().filter(Objects::nonNull).toList();

        return new Order(
                UUID.randomUUID().toString(),
                request.customerId(),
                productIds,
                List.copyOf(products),
                total,
                discountApplied,
                LocalDateTime.now(),
                OrderStatus.COMPLETED
        );
    }

    private Order buildFailedOrder(OrderRequest request, Throwable ex) {
        List<String> productIds = request == null || request.productIds() == null
                ? List.of()
                : request.productIds().stream().filter(Objects::nonNull).toList();

        String customerId = request == null ? null : request.customerId();

        return new Order(
                UUID.randomUUID().toString(),
                customerId,
                productIds,
                List.of(),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                false,
                LocalDateTime.now(),
                OrderStatus.FAILED
        );
    }
}
