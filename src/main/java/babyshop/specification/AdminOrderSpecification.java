package babyshop.specification;

import java.time.ZoneId;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import babyshop.dto.order.AdminOrderFilterRequest;

import babyshop.entity.Order;
import babyshop.entity.User;

public final class AdminOrderSpecification {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private AdminOrderSpecification() {
    }

    // ==========================================
    // DYNAMIC FILTER
    // ==========================================

    public static Specification<Order> filter(
            AdminOrderFilterRequest request) {

        return (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            // ==================================
            // SEARCH
            // ==================================

            if (request.search() != null

                    && !request.search().isBlank()) {

                String search = "%"

                    + escapeLike(
                        request.search()
                            .trim()
                            .toLowerCase(Locale.ROOT)
                    )

                    + "%";

                Join<Order, User> user =
                        root.join(
                            "user",
                            JoinType.INNER
                        );

                predicates.add(

                    cb.or(

                        cb.like(
                            cb.lower(
                                root.get("orderNumber")
                            ),
                            search,
                            '\\'
                        ),

                        cb.like(
                            cb.lower(
                                root.get("customerEmail")
                            ),
                            search,
                            '\\'
                        ),

                        cb.like(
                            cb.lower(
                                user.get("firstName")
                            ),
                            search,
                            '\\'
                        ),

                        cb.like(
                            cb.lower(
                                user.get("lastName")
                            ),
                            search,
                            '\\'
                        ),

                        cb.like(

                            cb.lower(

                                cb.concat(

                                    cb.concat(
                                        user.<String>get(
                                            "firstName"
                                        ),
                                        " "
                                    ),

                                    user.<String>get(
                                        "lastName"
                                    )
                                )
                            ),

                            search,

                            '\\'
                        )
                    )
                );
            }

            // ==================================
            // CUSTOMER FILTER
            // ==================================

            if (request.userId() != null) {

                predicates.add(

                    cb.equal(

                        root.get("user").get("id"),

                        request.userId()
                    )
                );
            }

            // ==================================
            // ORDER STATUS
            // ==================================

            if (request.status() != null) {

                predicates.add(

                    cb.equal(

                        root.get("status"),

                        request.status()
                    )
                );
            }

            // ==================================
            // PAYMENT STATUS
            // ==================================

            if (request.paymentStatus() != null) {

                predicates.add(

                    cb.equal(

                        root.get("paymentStatus"),

                        request.paymentStatus()
                    )
                );
            }

            // ==================================
            // STOCK STATUS
            // ==================================

            if (request.stockStatus() != null) {

                predicates.add(

                    cb.equal(

                        root.get("stockStatus"),

                        request.stockStatus()
                    )
                );
            }

            // ==================================
            // START DATE
            // ==================================

            if (request.startDate() != null) {

                predicates.add(

                    cb.greaterThanOrEqualTo(

                        root.get("createdAt"),

                        request.startDate()

                            .atStartOfDay(ZONE_ID)

                            .toInstant()
                    )
                );
            }

            // ==================================
            // END DATE
            // ==================================

            if (request.endDate() != null) {

                predicates.add(

                    cb.lessThan(

                        root.get("createdAt"),

                        request.endDate()

                            .plusDays(1)

                            .atStartOfDay(ZONE_ID)

                            .toInstant()
                    )
                );
            }

            // ==================================
            // MINIMUM TOTAL
            // ==================================

            if (request.minTotal() != null) {

                predicates.add(

                    cb.greaterThanOrEqualTo(

                        root.get("totalPrice"),

                        request.minTotal()
                    )
                );
            }

            // ==================================
            // MAXIMUM TOTAL
            // ==================================

            if (request.maxTotal() != null) {

                predicates.add(

                    cb.lessThanOrEqualTo(

                        root.get("totalPrice"),

                        request.maxTotal()
                    )
                );
            }

            return cb.and(

                predicates.toArray(
                    new Predicate[0]
                )
            );
        };
    }

    // ==========================================
    // ESCAPE LIKE CHARACTERS
    // ==========================================

    private static String escapeLike(String value) {

        return value

                .replace("\\", "\\\\")

                .replace("%", "\\%")

                .replace("_", "\\_");
    }
}