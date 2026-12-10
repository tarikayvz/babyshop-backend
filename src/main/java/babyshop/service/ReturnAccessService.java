package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.ReturnRequest;
import babyshop.entity.User;

import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnAccessService {

    private final UserRepository userRepository;

    private final OrderRepository orderRepository;

    private final ReturnRequestRepository returnRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public User lockActiveAdmin(Long adminId) {

        return lockActiveUser(
                adminId,
                UserRole.ADMIN
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public User lockActiveCustomer(Long userId) {

        return lockActiveUser(
                userId,
                UserRole.CUSTOMER
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ReturnRequest lockAdminReturn(Long returnId) {

        Long orderId = returnRepository

                .findOrderIdByReturnId(returnId)

                .orElseThrow(this::notFound);

        orderRepository

                .findByIdForUpdate(orderId)

                .orElseThrow(this::notFound);

        return returnRepository

                .findByIdForUpdate(returnId)

                .orElseThrow(this::notFound);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public ReturnRequest lockCustomerReturn(

            Long userId,
            Long returnId) {

        Long orderId = returnRepository

                .findOrderIdByReturnId(returnId)

                .orElseThrow(this::notFound);

        Order order = orderRepository

                .findByIdAndUserIdForUpdate(
                        orderId,
                        userId
                )

                .orElseThrow(this::notFound);

        ReturnRequest request = returnRepository

                .findByIdAndUserIdForUpdate(
                        returnId,
                        userId
                )

                .orElseThrow(this::notFound);

        if (!request.getOrder().getId()
                .equals(order.getId())) {

            throw notFound();
        }

        return request;
    }

    private User lockActiveUser(

            Long userId,
            UserRole expectedRole) {

        User user = userRepository

                .findByIdForUpdate(userId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,
                        "USER_NOT_FOUND",
                        "Kullanici bulunamadi"
                ));

        if (!user.isActive()
                || user.getRole() != expectedRole) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,
                    "RETURN_ACCESS_DENIED",
                    "Iade islemine erisim reddedildi"
            );
        }

        return user;
    }

    private ApiException notFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,
                "RETURN_NOT_FOUND",
                "Iade talebi bulunamadi"
        );
    }
}