package babyshop.service;

import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.OrderItem;
import babyshop.enums.ReturnItemStatus;
import babyshop.exception.ApiException;
import babyshop.repository.ReturnItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnQuantityService {

    private static final Set<ReturnItemStatus>
            WAITING_STATUSES = Set.of(

                    ReturnItemStatus.APPROVED,

                    ReturnItemStatus.RECEIVED
            );

    private static final Set<ReturnItemStatus>
            ACCEPTED_STATUSES = Set.of(

                    ReturnItemStatus.ACCEPTED,

                    ReturnItemStatus.COMPLETED
            );

    private final ReturnItemRepository itemRepository;

    public long getPendingQuantity(Long orderItemId) {

        Long quantity = itemRepository

                .sumRequestedQuantityByOrderItemIdAndStatus(

                        orderItemId,

                        ReturnItemStatus.REQUESTED
                );

        return quantity != null ? quantity : 0L;
    }

    public long getApprovedQuantity(Long orderItemId) {

        Long quantity = itemRepository

                .sumAllocatedReturnQuantity(

                        orderItemId,

                        WAITING_STATUSES,

                        ACCEPTED_STATUSES
                );

        return quantity != null ? quantity : 0L;
    }

    public long getAvailableQuantity(OrderItem orderItem) {

        long pending =
                getPendingQuantity(orderItem.getId());

        long approved =
                getApprovedQuantity(orderItem.getId());

        return Math.max(

                0L,

                (long) orderItem.getQuantity()

                        - pending

                        - approved
        );
    }

    public void validateQuantity(

            OrderItem orderItem,

            int requestedQuantity) {

        if (requestedQuantity <= 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RETURN_QUANTITY",

                    "Iade miktari sifirdan buyuk olmali"
            );
        }

        long available =
                getAvailableQuantity(orderItem);

        if (requestedQuantity > available) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "RETURN_QUANTITY_EXCEEDED",

                    "Iade edilebilir miktar asildi. Kalan: "
                            + available
            );
        }
    }
}