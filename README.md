# TP1 Solution

## Exécution

```bash
../../02_demos/demo_fondamentaux/mvnw -f pom.xml test
```

## Pipeline `processOrder`

1. Validation de la requête (`customerId`, liste des IDs).
2. Transformation des IDs en `Flux<String>`, suppression des IDs vides/null, limite à 100.
3. Traitement parallèle des IDs avec `parallel()` + `Schedulers.parallel()`.
4. Récupération produit via `ProductRepository.findById`, erreur par produit ignorée avec `onErrorResume`.
5. Filtrage des produits sans stock.
6. Calcul de réduction (10% électronique, 5% autres) et création de `ProductWithPrice`.
7. Agrégation avec `collectList`, calcul du total, création de `Order` `COMPLETED`.
8. `timeout(5s)` puis fallback `Order` `FAILED` en cas d'erreur globale.
