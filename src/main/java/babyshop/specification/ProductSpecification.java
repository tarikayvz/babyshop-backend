package babyshop.specification;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.*;

import babyshop.dto.product.ProductFilterRequest;

import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.ProductStatus;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> filter(
            ProductFilterRequest filter,
            Collection<Long> visibleCategoryIds) {

        return (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // ==================================
            // ACTIVE PRODUCT
            // ==================================

            predicates.add(

                    cb.equal(
                        root.get("status"),
                        ProductStatus.ACTIVE
                    )
            );

            // ==================================
            // VISIBLE CATEGORIES
            // ==================================

            if (visibleCategoryIds.isEmpty()) {

                return cb.disjunction();
            }

            predicates.add(

                    root.get("category")
                        .get("id")
                        .in(visibleCategoryIds)
            );

            // ==================================
            // SEARCH
            // ==================================

            if (filter.search() != null

                    && !filter.search().isBlank()) {

                String search = "%"

                        + escapeLike(
                            filter.search()
                                .trim()
                                .toLowerCase(Locale.ROOT)
                        )

                        + "%";

                predicates.add(

                    cb.or(

                        cb.like(
                            cb.lower(root.get("name")),
                            search,
                            '\\'
                        ),

                        cb.like(
                            cb.lower(
                                root.get("shortDescription")
                            ),
                            search,
                            '\\'
                        ),

                        cb.like(
                            cb.lower(root.get("description")),
                            search,
                            '\\'
                        )
                    )
                );
            }

            // ==================================
            // PRODUCT TYPE
            // ==================================

            Predicate simpleProduct =
                    cb.isFalse(
                        root.get("hasVariants")
                    );

            Predicate variantProduct =
                    cb.isTrue(
                        root.get("hasVariants")
                    );

            Expression<BigDecimal> simplePrice =
                    cb.coalesce(

                        root.<BigDecimal>get("salePrice"),

                        root.<BigDecimal>get("price")
                    );

            // ==================================
            // SIMPLE PRODUCT FILTERS
            // ==================================

            List<Predicate> simpleFilters =
                    new ArrayList<>();

            simpleFilters.add(simpleProduct);

            if (filter.minPrice() != null) {

                simpleFilters.add(

                    cb.greaterThanOrEqualTo(
                        simplePrice,
                        filter.minPrice()
                    )
                );
            }

            if (filter.maxPrice() != null) {

                simpleFilters.add(

                    cb.lessThanOrEqualTo(
                        simplePrice,
                        filter.maxPrice()
                    )
                );
            }

            if (filter.inStock() != null) {

                simpleFilters.add(

                    filter.inStock()

                        ? cb.gt(
                            root.<Integer>get("stockQuantity"),
                            0
                        )

                        : cb.equal(
                            root.get("stockQuantity"),
                            0
                        )
                );
            }

            if (filter.discounted() != null) {

                simpleFilters.add(

                    filter.discounted()

                        ? cb.isNotNull(root.get("salePrice"))

                        : cb.isNull(root.get("salePrice"))
                );
            }

            // ==================================
            // VARIANT SUBQUERY
            // ==================================

            Subquery<Long> variantQuery =
                    query.subquery(Long.class);

            Root<ProductVariant> variant =
                    variantQuery.from(ProductVariant.class);

            List<Predicate> variantFilters =
                    new ArrayList<>();

            variantFilters.add(

                    cb.equal(
                        variant.get("product").get("id"),
                        root.get("id")
                    )
            );

            variantFilters.add(

                    cb.isTrue(variant.get("active"))
            );

            Expression<BigDecimal> variantPrice =
                    cb.coalesce(

                        variant.<BigDecimal>get("salePrice"),

                        variant.<BigDecimal>get("price")
                    );

            if (filter.minPrice() != null) {

                variantFilters.add(

                    cb.greaterThanOrEqualTo(
                        variantPrice,
                        filter.minPrice()
                    )
                );
            }

            if (filter.maxPrice() != null) {

                variantFilters.add(

                    cb.lessThanOrEqualTo(
                        variantPrice,
                        filter.maxPrice()
                    )
                );
            }

            if (Boolean.TRUE.equals(filter.inStock())) {

                variantFilters.add(

                    cb.gt(
                        variant.<Integer>get("stockQuantity"),
                        0
                    )
                );
            }

            if (Boolean.TRUE.equals(filter.discounted())) {

                variantFilters.add(

                    cb.isNotNull(
                        variant.get("salePrice")
                    )
                );
            }

            variantQuery.select(

                    variant.<Long>get("id")

            ).where(

                    variantFilters.toArray(new Predicate[0])
            );

            List<Predicate> variantProductFilters =
                    new ArrayList<>();

            variantProductFilters.add(variantProduct);

            variantProductFilters.add(
                    cb.exists(variantQuery)
            );

            // ==================================
            // OUT OF STOCK VARIANT PRODUCT
            // ==================================

            if (Boolean.FALSE.equals(filter.inStock())) {

                Subquery<Long> stockQuery =
                        query.subquery(Long.class);

                Root<ProductVariant> stockVariant =
                        stockQuery.from(ProductVariant.class);

                stockQuery.select(

                    stockVariant.<Long>get("id")

                ).where(

                    cb.equal(
                        stockVariant.get("product").get("id"),
                        root.get("id")
                    ),

                    cb.isTrue(
                        stockVariant.get("active")
                    ),

                    cb.gt(
                        stockVariant.<Integer>get("stockQuantity"),
                        0
                    )
                );

                variantProductFilters.add(

                    cb.not(cb.exists(stockQuery))
                );
            }

            // ==================================
            // NON-DISCOUNTED VARIANT PRODUCT
            // ==================================

            if (Boolean.FALSE.equals(filter.discounted())) {

                Subquery<Long> discountQuery =
                        query.subquery(Long.class);

                Root<ProductVariant> discountVariant =
                        discountQuery.from(
                            ProductVariant.class
                        );

                discountQuery.select(

                    discountVariant.<Long>get("id")

                ).where(

                    cb.equal(
                        discountVariant.get("product").get("id"),
                        root.get("id")
                    ),

                    cb.isTrue(
                        discountVariant.get("active")
                    ),

                    cb.isNotNull(
                        discountVariant.get("salePrice")
                    )
                );

                variantProductFilters.add(

                    cb.not(cb.exists(discountQuery))
                );
            }

            // ==================================
            // COMBINE PRODUCT FILTERS
            // ==================================

            predicates.add(

                cb.or(

                    cb.and(
                        simpleFilters.toArray(
                            new Predicate[0]
                        )
                    ),

                    cb.and(
                        variantProductFilters.toArray(
                            new Predicate[0]
                        )
                    )
                )
            );

            // ==================================
            // OTHER FILTERS
            // ==================================

            if (filter.featured() != null) {

                predicates.add(

                    cb.equal(
                        root.get("featured"),
                        filter.featured()
                    )
                );
            }

            if (filter.giftBoxEligible() != null) {

                predicates.add(

                    cb.equal(
                        root.get("giftBoxEligible"),
                        filter.giftBoxEligible()
                    )
                );
            }

            if (filter.handmade() != null) {

                predicates.add(

                    cb.equal(
                        root.get("handmade"),
                        filter.handmade()
                    )
                );
            }

            // ==================================
            // SORTING
            // ==================================

            if (query.getResultType() != Long.class

                    && query.getResultType() != long.class) {

                switch (filter.sort()) {

                    case NEWEST -> query.orderBy(

                        cb.desc(root.get("createdAt")),

                        cb.desc(root.get("id"))
                    );

                    case OLDEST -> query.orderBy(

                        cb.asc(root.get("createdAt")),

                        cb.asc(root.get("id"))
                    );

                    case NAME_ASC -> query.orderBy(

                        cb.asc(
                            cb.lower(root.get("name"))
                        ),

                        cb.asc(root.get("id"))
                    );

                    case NAME_DESC -> query.orderBy(

                        cb.desc(
                            cb.lower(root.get("name"))
                        ),

                        cb.asc(root.get("id"))
                    );

                    case PRICE_ASC -> query.orderBy(

                        cb.asc(
                            resolveSortingPrice(
                                root,
                                query,
                                cb
                            )
                        ),

                        cb.asc(root.get("id"))
                    );

                    case PRICE_DESC -> query.orderBy(

                        cb.desc(
                            resolveSortingPrice(
                                root,
                                query,
                                cb
                            )
                        ),

                        cb.asc(root.get("id"))
                    );
                }
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }

    // ==========================================
    // SORTING PRICE
    // ==========================================

    private static Expression<BigDecimal> resolveSortingPrice(
            Root<Product> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb) {

        Subquery<BigDecimal> priceQuery =
                query.subquery(BigDecimal.class);

        Root<ProductVariant> variant =
                priceQuery.from(ProductVariant.class);

        Expression<BigDecimal> effectivePrice =
                cb.coalesce(

                    variant.<BigDecimal>get("salePrice"),

                    variant.<BigDecimal>get("price")
                );

        priceQuery.select(

                cb.min(effectivePrice)

        ).where(

                cb.equal(
                    variant.get("product").get("id"),
                    root.get("id")
                ),

                cb.isTrue(variant.get("active"))
        );

        return cb.<BigDecimal>selectCase()

                .when(

                    cb.isTrue(root.get("hasVariants")),

                    priceQuery
                )

                .otherwise(

                    cb.coalesce(

                        root.<BigDecimal>get("salePrice"),

                        root.<BigDecimal>get("price")
                    )
                );
    }

    // ==========================================
    // ESCAPE SEARCH
    // ==========================================

    private static String escapeLike(String value) {

        return value

                .replace("\\", "\\\\")

                .replace("%", "\\%")

                .replace("_", "\\_");
    }
}