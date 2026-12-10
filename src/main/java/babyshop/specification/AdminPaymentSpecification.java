package babyshop.specification;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import babyshop.entity.Payment;

import babyshop.dto.payment.AdminPaymentFilterRequest;

public final class AdminPaymentSpecification {

    private AdminPaymentSpecification() {
    }

    public static Specification<Payment> filter(
            AdminPaymentFilterRequest filter
    ) {

        return (root, query, cb) -> {

            List<Predicate> predicates =
                    new ArrayList<>();

            if (filter.orderId() != null) {

                predicates.add(

                    cb.equal(

                        root.get("order").get("id"),

                        filter.orderId()
                    )
                );
            }

            if (filter.customerId() != null) {

                predicates.add(

                    cb.equal(

                        root.get("order")
                            .get("user")
                            .get("id"),

                        filter.customerId()
                    )
                );
            }

            if (filter.provider() != null) {

                predicates.add(

                    cb.equal(

                        root.get("provider"),

                        filter.provider()
                    )
                );
            }

            if (filter.status() != null) {

                predicates.add(

                    cb.equal(

                        root.get("status"),

                        filter.status()
                    )
                );
            }

            return cb.and(
                predicates.toArray(Predicate[]::new)
            );
        };
    }
}