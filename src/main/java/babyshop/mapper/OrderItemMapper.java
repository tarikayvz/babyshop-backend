package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.entity.OrderItem;
import babyshop.entity.OrderItemComponent;

import babyshop.dto.order.OrderItemResponse;
import babyshop.dto.order.OrderItemComponentResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderItemMapper {

    private final OrderSnapshotMapper snapshotMapper;

    // ==========================================
    // COMPONENT RESPONSE
    // ==========================================

    public OrderItemComponentResponse toComponentResponse(
            OrderItemComponent component) {

        return new OrderItemComponentResponse(

            component.getId(),

            component.getProduct().getId(),

            component.getVariant() != null
                ? component.getVariant().getId()
                : null,

            component.getProductName(),

            component.getProductSlug(),

            component.getSku(),

            component.getImageUrl(),

            component.getQuantityPerBox(),

            component.getTotalQuantity(),

            component.getUnitPrice(),

            component.getTotalPrice(),

            snapshotMapper.deserializeOptions(
                component.getSelectedOptions()
            )
        );
    }

    // ==========================================
    // ITEM RESPONSE
    // ==========================================

    public OrderItemResponse toResponse(

            OrderItem item,

            List<OrderItemComponent> components) {

        List<OrderItemComponentResponse> componentResponses =
                components.stream()

                    .map(this::toComponentResponse)

                    .toList();

        return new OrderItemResponse(

            item.getId(),

            item.getItemType(),

            item.getProduct() != null
                ? item.getProduct().getId()
                : null,

            item.getVariant() != null
                ? item.getVariant().getId()
                : null,

            item.getGiftBox() != null
                ? item.getGiftBox().getId()
                : null,

            item.getName(),

            item.getSlug(),

            item.getSku(),

            item.getImageUrl(),

            item.getQuantity(),

            item.getOriginalUnitPrice(),

            item.getUnitPrice(),

            item.getDiscountAmount(),

            item.getPackagingFee(),

            item.getTotalPrice(),

            item.getPreparationDays(),

            snapshotMapper.deserializeOptions(
                item.getSelectedOptions()
            ),

            componentResponses,

            item.getPromotionDiscountAmount()
        );
    }
}