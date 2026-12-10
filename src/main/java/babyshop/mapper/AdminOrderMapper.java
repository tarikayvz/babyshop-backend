package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.Order;
import babyshop.entity.User;

import babyshop.dto.order.AdminOrderSummaryResponse;

@Component
public class AdminOrderMapper {

    public AdminOrderSummaryResponse toSummaryResponse(
            Order order) {

        User customer = order.getUser();

        String customerName =

                customer.getFirstName()

                + " "

                + customer.getLastName();

        return new AdminOrderSummaryResponse(

            order.getId(),

            order.getOrderNumber(),

            customer.getId(),

            customerName,

            order.getCustomerEmail(),

            order.getStatus(),

            order.getPaymentStatus(),

            order.getStockStatus(),

            order.getCurrency(),

            order.getTotalPrice(),

            order.getPreparationDays(),

            order.getPaymentExpiresAt(),

            order.getCreatedAt(),

            order.getUpdatedAt()
        );
    }
}