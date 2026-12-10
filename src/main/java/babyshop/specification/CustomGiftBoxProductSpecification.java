package babyshop.specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.*;

import org.springframework.data.jpa.domain.Specification;

import babyshop.dto.customgiftbox.CustomGiftBoxProductFilterRequest;

import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.ProductStatus;

public final class CustomGiftBoxProductSpecification {

    private CustomGiftBoxProductSpecification() {}

    public static Specification<Product> filter(

            CustomGiftBoxProductFilterRequest filter,

            Collection<Long> visibleCategoryIds,

            boolean allowDiscountedProducts) {

        return (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // ==================================
            // ACTIVE PRODUCTS
            // ==================================

            predicates.add(

                cb.equal(

                    root.get("status"),

                    ProductStatus.ACTIVE
                )
            );

            predicates.add(

                cb.isTrue(
                    root.get("giftBoxEligible")
                )
            );

            // ==================================
            // CATEGORY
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
                            cb.lower(root.get("shortDescription")),
                            search,
                            '\\'
                        )
                    )
                );
            }

            // ==================================
            // SIMPLE PRODUCT PRICE
            // ==================================

            Expression<BigDecimal> simplePrice =

                cb.coalesce(

                    root.<BigDecimal>get("salePrice"),

                    root.<BigDecimal>get("price")
                );

            List<Predicate> simplePredicates =
                    new ArrayList<>();

            simplePredicates.add(

                cb.isFalse(
                    root.get("hasVariants")
                )
            );

            simplePredicates.add(

                cb.greaterThan(
                    root.<Integer>get("stockQuantity"),
                    0
                )
            );

            if (!allowDiscountedProducts) {

                simplePredicates.add(

                    cb.isNull(
                        root.get("salePrice")
                    )
                );
            }

            addPricePredicates(

                simplePredicates,

                simplePrice,

                filter,

                cb
            );

            // ==================================
            // VARIANT PRODUCT
            // ==================================

            Subquery<Long> variantQuery =
                    query.subquery(Long.class);

            Root<ProductVariant> variant =
                    variantQuery.from(ProductVariant.class);

            List<Predicate> variantPredicates =

                    createVariantPredicates(

                        root,

                        variant,

                        filter,

                        allowDiscountedProducts,

                        cb
                    );

            variantQuery.select(
                variant.get("id")
            );

            variantQuery.where(

                variantPredicates.toArray(
                    Predicate[]::new
                )
            );

            Predicate variantProduct =

                cb.and(

                    cb.isTrue(
                        root.get("hasVariants")
                    ),

                    cb.exists(variantQuery)
                );

            predicates.add(

                cb.or(

                    cb.and(

                        simplePredicates.toArray(
                            Predicate[]::new
                        )
                    ),

                    variantProduct
                )
            );

            // ==================================
            // SORTING
            // ==================================

            boolean countQuery =

                query.getResultType() == Long.class

                || query.getResultType() == long.class;

            if (!countQuery) {

                Subquery<BigDecimal> minPriceQuery =

                    query.subquery(BigDecimal.class);

                Root<ProductVariant> priceVariant =

                    minPriceQuery.from(
                        ProductVariant.class
                    );

                Expression<BigDecimal> variantPrice =

                    cb.coalesce(

                        priceVariant.<BigDecimal>get(
                            "salePrice"
                        ),

                        priceVariant.<BigDecimal>get(
                            "price"
                        )
                    );

                minPriceQuery.select(

                    cb.least(variantPrice)
                );

                minPriceQuery.where(

                    createVariantPredicates(

                        root,

                        priceVariant,

                        filter,

                        allowDiscountedProducts,

                        cb

                    ).toArray(Predicate[]::new)
                );

                Expression<BigDecimal> effectivePrice =

                    cb.<BigDecimal>selectCase()

                        .when(

                            cb.isTrue(
                                root.get("hasVariants")
                            ),

                            minPriceQuery
                        )

                        .otherwise(simplePrice);

                Order order = switch (filter.sort()) {

                    case PRICE_ASC ->
                        cb.asc(effectivePrice);

                    case PRICE_DESC ->
                        cb.desc(effectivePrice);

                    case NAME_ASC ->
                        cb.asc(root.get("name"));

                    case NAME_DESC ->
                        cb.desc(root.get("name"));

                    case OLDEST ->
                        cb.asc(root.get("createdAt"));

                    case NEWEST ->
                        cb.desc(root.get("createdAt"));
                };

                query.orderBy(

                    order,

                    cb.asc(root.get("id"))
                );
            }

            return cb.and(

                predicates.toArray(
                    Predicate[]::new
                )
            );
        };
    }

    // ==========================================
    // VARIANT PREDICATES
    // ==========================================

    private static List<Predicate> createVariantPredicates(

            Root<Product> product,

            Root<ProductVariant> variant,

            CustomGiftBoxProductFilterRequest filter,

            boolean allowDiscountedProducts,

            CriteriaBuilder cb) {

        List<Predicate> predicates =
                new ArrayList<>();

        predicates.add(

            cb.equal(

                variant.get("product").get("id"),

                product.get("id")
            )
        );

        predicates.add(

            cb.isTrue(
                variant.get("active")
            )
        );

        predicates.add(

            cb.greaterThan(

                variant.<Integer>get("stockQuantity"),

                0
            )
        );

        if (!allowDiscountedProducts) {

            predicates.add(

                cb.isNull(
                    variant.get("salePrice")
                )
            );
        }

        Expression<BigDecimal> price =

            cb.coalesce(

                variant.<BigDecimal>get("salePrice"),

                variant.<BigDecimal>get("price")
            );

        addPricePredicates(

            predicates,

            price,

            filter,

            cb
        );

        return predicates;
    }

    // ==========================================
    // PRICE FILTER
    // ==========================================

    private static void addPricePredicates(

            List<Predicate> predicates,

            Expression<BigDecimal> price,

            CustomGiftBoxProductFilterRequest filter,

            CriteriaBuilder cb) {

        if (filter.minPrice() != null) {

            predicates.add(

                cb.greaterThanOrEqualTo(

                    price,

                    filter.minPrice()
                )
            );
        }

        if (filter.maxPrice() != null) {

            predicates.add(

                cb.lessThanOrEqualTo(

                    price,

                    filter.maxPrice()
                )
            );
        }
    }

    // ==========================================
    // ESCAPE LIKE
    // ==========================================

    private static String escapeLike(String value) {

        return value

                .replace("\\", "\\\\")

                .replace("%", "\\%")

                .replace("_", "\\_");
    }
}