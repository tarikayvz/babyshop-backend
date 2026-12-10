package babyshop.specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import babyshop.dto.giftbox.GiftBoxFilterRequest;

import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.GiftBoxStatus;
import babyshop.enums.ProductStatus;

public final class GiftBoxSpecification {

    private GiftBoxSpecification() {}

    public static Specification<GiftBox> filter(

            GiftBoxFilterRequest filter,

            Collection<Long> visibleCategoryIds) {

        return (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // ==================================
            // ACTIVE GIFT BOX
            // ==================================

            predicates.add(

                cb.equal(

                    root.get("status"),

                    GiftBoxStatus.ACTIVE
                )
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

                            cb.lower(
                                root.get("description")
                            ),

                            search,

                            '\\'
                        )
                    )
                );
            }

            // ==================================
            // EFFECTIVE PRICE
            // ==================================

            Expression<BigDecimal> effectivePrice =

                cb.coalesce(

                    root.<BigDecimal>get("salePrice"),

                    root.<BigDecimal>get("price")
                );

            if (filter.minPrice() != null) {

                predicates.add(

                    cb.greaterThanOrEqualTo(

                        effectivePrice,

                        filter.minPrice()
                    )
                );
            }

            if (filter.maxPrice() != null) {

                predicates.add(

                    cb.lessThanOrEqualTo(

                        effectivePrice,

                        filter.maxPrice()
                    )
                );
            }

            // ==================================
            // FEATURED
            // ==================================

            if (filter.featured() != null) {

                predicates.add(

                    cb.equal(

                        root.get("featured"),

                        filter.featured()
                    )
                );
            }

            // ==================================
            // DISCOUNTED
            // ==================================

            if (filter.discounted() != null) {

                predicates.add(

                    filter.discounted()

                        ? cb.isNotNull(
                            root.get("salePrice")
                        )

                        : cb.isNull(
                            root.get("salePrice")
                        )
                );
            }

            // ==================================
            // NON-EMPTY GIFT BOX
            // ==================================

            Subquery<Long> itemQuery =
                    query.subquery(Long.class);

            Root<GiftBoxItem> itemRoot =
                    itemQuery.from(GiftBoxItem.class);

            itemQuery.select(itemRoot.get("id"));

            itemQuery.where(

                cb.equal(

                    itemRoot.get("giftBox").get("id"),

                    root.get("id")
                )
            );

            predicates.add(cb.exists(itemQuery));

            // ==================================
            // INVALID ITEMS
            // ==================================

            Subquery<Long> invalidQuery =
                    query.subquery(Long.class);

            Root<GiftBoxItem> invalidItem =
                    invalidQuery.from(GiftBoxItem.class);

            Join<GiftBoxItem, Product> product =
                    invalidItem.join("product");

            Join<GiftBoxItem, ProductVariant> variant =
                    invalidItem.join(
                        "variant",
                        JoinType.LEFT
                    );

            Predicate invalidCategory =

                visibleCategoryIds.isEmpty()

                    ? cb.conjunction()

                    : cb.not(

                        product.get("category")
                            .get("id")
                            .in(visibleCategoryIds)
                    );

            Predicate invalidVariant = cb.or(

                cb.and(

                    cb.isTrue(
                        product.get("hasVariants")
                    ),

                    cb.or(

                        cb.isNull(
                            variant.get("id")
                        ),

                        cb.isFalse(
                            variant.get("active")
                        ),

                        cb.notEqual(

                            variant.get("product").get("id"),

                            product.get("id")
                        )
                    )
                ),

                cb.and(

                    cb.isFalse(
                        product.get("hasVariants")
                    ),

                    cb.isNotNull(
                        variant.get("id")
                    )
                )
            );

            invalidQuery.select(
                invalidItem.get("id")
            );

            invalidQuery.where(

                cb.equal(

                    invalidItem.get("giftBox").get("id"),

                    root.get("id")
                ),

                cb.or(

                    cb.notEqual(

                        product.get("status"),

                        ProductStatus.ACTIVE
                    ),

                    cb.isFalse(
                        product.get("giftBoxEligible")
                    ),

                    invalidCategory,

                    invalidVariant
                )
            );

            predicates.add(

                cb.not(cb.exists(invalidQuery))
            );

            // ==================================
            // STOCK FILTER
            // ==================================

            if (filter.inStock() != null) {

                Subquery<Long> stockQuery =
                        query.subquery(Long.class);

                Root<GiftBoxItem> stockItem =
                        stockQuery.from(GiftBoxItem.class);

                Join<GiftBoxItem, Product> stockProduct =
                        stockItem.join("product");

                Join<GiftBoxItem, ProductVariant> stockVariant =
                        stockItem.join(
                            "variant",
                            JoinType.LEFT
                        );

                Expression<Integer> stockQuantity =

                    cb.<Integer>selectCase()

                        .when(

                            cb.isNotNull(
                                stockVariant.get("id")
                            ),

                            stockVariant.<Integer>get(
                                "stockQuantity"
                            )
                        )

                        .otherwise(

                            stockProduct.<Integer>get(
                                "stockQuantity"
                            )
                        );

                stockQuery.select(
                    stockItem.get("id")
                );

                stockQuery.where(

                    cb.equal(

                        stockItem.get("giftBox").get("id"),

                        root.get("id")
                    ),

                    cb.lessThan(

                        stockQuantity,

                        stockItem.<Integer>get("quantity")
                    )
                );

                predicates.add(

                    filter.inStock()

                        ? cb.not(cb.exists(stockQuery))

                        : cb.exists(stockQuery)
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

                    case PRICE_ASC -> query.orderBy(

                        cb.asc(effectivePrice),

                        cb.asc(root.get("id"))
                    );

                    case PRICE_DESC -> query.orderBy(

                        cb.desc(effectivePrice),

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
                }
            }

            return cb.and(

                predicates.toArray(new Predicate[0])
            );
        };
    }

    private static String escapeLike(String value) {

        return value

                .replace("\\", "\\\\")

                .replace("%", "\\%")

                .replace("_", "\\_");
    }
}