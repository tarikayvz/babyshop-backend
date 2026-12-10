package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.returns.AdminReturnItemResponse;
import babyshop.dto.returns.ReturnItemResponse;

import babyshop.entity.OrderItem;
import babyshop.entity.ReturnItem;

@Component
public class ReturnItemMapper {

    public ReturnItemResponse toResponse(
            ReturnItem item) {

        OrderItem orderItem = item.getOrderItem();

        return new ReturnItemResponse(

                item.getId(),
                orderItem.getId(),

                orderItem.getName(),
                orderItem.getSku(),
                orderItem.getImageUrl(),

                orderItem.getQuantity(),
                item.getQuantity(),
                item.getApprovedQuantity(),
                item.getReceivedQuantity(),
                item.getRestockedQuantity(),

                item.getRemainingReceiveQuantity(),
                item.getRemainingRestockQuantity(),

                item.getStatus(),
                item.getItemCondition(),
                item.getReason(),

                item.getCustomerNote(),

                item.getUnitRefundAmount(),
                item.getRequestedRefundAmount(),
                item.getApprovedRefundAmount(),

                item.isInspected(),
                item.isFullyReceived(),
                item.isRestockable(),

                item.getInspectedAt(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    public AdminReturnItemResponse toAdminResponse(
            ReturnItem item) {

        return new AdminReturnItemResponse(

                toResponse(item),
                item.getInspectionNote()
        );
    }
}