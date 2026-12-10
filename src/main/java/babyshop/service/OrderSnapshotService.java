package babyshop.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.OrderItem;
import babyshop.entity.OrderItemComponent;
import babyshop.entity.OrderAddress;
import babyshop.entity.UserAddress;

import babyshop.enums.OrderAddressType;
import babyshop.enums.CartItemType;

import babyshop.dto.cart.CartResponse;
import babyshop.dto.cart.CartItemResponse;
import babyshop.dto.cart.CartItemComponentResponse;

import babyshop.mapper.OrderAddressMapper;
import babyshop.mapper.OrderSnapshotMapper;

import babyshop.repository.OrderItemRepository;
import babyshop.repository.OrderItemComponentRepository;
import babyshop.repository.OrderAddressRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.GiftBoxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderSnapshotService {

    private final OrderItemRepository itemRepository;

    private final OrderItemComponentRepository componentRepository;

    private final OrderAddressRepository addressRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final GiftBoxRepository giftBoxRepository;

    private final OrderAddressMapper addressMapper;

    private final OrderSnapshotMapper snapshotMapper;

    private final PromotionAllocationService promotionAllocationService;

    // ==========================================
    // SAVE ORDER SNAPSHOTS
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveSnapshots(

            Order order,

            CartResponse cart,

            UserAddress shippingAddress,

            UserAddress billingAddress) {

        saveAddresses(

            order,

            shippingAddress,

            billingAddress
        );

        List<OrderItemComponent> allComponents =
                new ArrayList<>();

        Map<Long, BigDecimal> promotionAllocations =
            promotionAllocationService.allocate(cart);

        BigDecimal allocatedTotal = BigDecimal.ZERO;
        BigDecimal itemsTotal = BigDecimal.ZERO;

        for (CartItemResponse source : cart.items()) {

            OrderItem item = createOrderItem(

                order,

                source
            );

            BigDecimal promotionDiscount = promotionAllocations
                .getOrDefault(source.id(), BigDecimal.ZERO);

            BigDecimal netTotal = source.totalPrice()
                .subtract(promotionDiscount);

            if (promotionDiscount.signum() < 0
                    || netTotal.compareTo(source.packagingFee()) < 0) {
                throw new IllegalStateException(
                    "Siparis kalemi kampanya indirimi gecersiz."
                );
            }

            item.setPromotionDiscountAmount(promotionDiscount);
            item.setDiscountAmount(source.discountAmount().add(promotionDiscount));
            item.setTotalPrice(netTotal);
            allocatedTotal = allocatedTotal.add(promotionDiscount);
            itemsTotal = itemsTotal.add(netTotal);

            OrderItem savedItem =
                    itemRepository.save(item);

            if (savedItem.hasComponents()) {

                if (source.components().isEmpty()) {

                    throw new IllegalStateException(
                        "Hediye kutusu icerigi bos olamaz"
                    );
                }

                BigDecimal boxCost = BigDecimal.ZERO;
                boolean known = true;
                for (CartItemComponentResponse component : source.components()) {
                    OrderItemComponent snapshot = createComponent(savedItem, component);
                    allComponents.add(snapshot);
                    if (snapshot.getUnitCost() == null) known = false;
                    else boxCost = boxCost.add(snapshot.getUnitCost()
                        .multiply(BigDecimal.valueOf(snapshot.getQuantityPerBox())));
                }
                if (known) {
                    savedItem.setUnitCost(boxCost);
                    savedItem.setTotalCost(boxCost.multiply(BigDecimal.valueOf(savedItem.getQuantity())));
                }
            }
        }

        if (allocatedTotal.compareTo(order.getPromotionDiscountAmount()) != 0
                || itemsTotal.compareTo(cart.totalPrice()) != 0) {
            throw new IllegalStateException("Siparis kalem toplamlarinda tutarsizlik.");
        }

        componentRepository.saveAll(allComponents);

        componentRepository.flush();
    }

    // ==========================================
    // CREATE ORDER ITEM
    // ==========================================

    private OrderItem createOrderItem(

            Order order,

            CartItemResponse source) {

        if (!source.available()) {

            throw new IllegalStateException(
                "Kullanilamayan sepet kalemi kaydedilemez"
            );
        }

        OrderItem item = new OrderItem();

        item.setOrder(order);

        item.setItemType(source.itemType());

        if (source.productId() != null) {

            item.setProduct(

                productRepository.getReferenceById(
                    source.productId()
                )
            );
        }

        if (source.variantId() != null) {

            item.setVariant(

                variantRepository.getReferenceById(
                    source.variantId()
                )
            );
        }

        if (source.giftBoxId() != null) {

            item.setGiftBox(

                giftBoxRepository.getReferenceById(
                    source.giftBoxId()
                )
            );
        }

        item.setName(source.name());

        item.setSlug(source.slug());

        item.setSku(source.sku());

        item.setImageUrl(source.imageUrl());

        item.setQuantity(source.quantity());

        item.setOriginalUnitPrice(
            source.originalUnitPrice()
        );

        item.setUnitPrice(source.unitPrice());

        item.setDiscountAmount(
            source.discountAmount()
        );

        item.setPackagingFee(
            source.packagingFee()
        );

        item.setTotalPrice(
            source.totalPrice()
        );

        item.setPreparationDays(
            source.preparationDays()
        );

        item.setSelectedOptions(

            snapshotMapper.serializeOptions(
                source.selectedOptions()
            )
        );

        if (item.isProduct()) {
            BigDecimal cost = item.getVariant() != null
                ? item.getVariant().getCostPrice()
                : item.getProduct().getCostPrice();
            item.setUnitCost(cost);
            if (cost != null) item.setTotalCost(cost.multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return item;
    }

    // ==========================================
    // CREATE COMPONENT
    // ==========================================

    private OrderItemComponent createComponent(

            OrderItem orderItem,

            CartItemComponentResponse source) {

        if (!source.available()) {

            throw new IllegalStateException(
                "Kutu bileseni kullanilabilir degil"
            );
        }

        OrderItemComponent component =
                new OrderItemComponent();

        component.setOrderItem(orderItem);

        component.setProduct(

            productRepository.getReferenceById(
                source.productId()
            )
        );

        if (source.variantId() != null) {

            component.setVariant(

                variantRepository.getReferenceById(
                    source.variantId()
                )
            );
        }

        component.setProductName(
            source.productName()
        );

        component.setProductSlug(
            source.productSlug()
        );

        component.setSku(source.sku());

        component.setImageUrl(source.imageUrl());

        component.setQuantityPerBox(
            source.quantity()
        );

        int totalQuantity = Math.multiplyExact(

            source.quantity(),

            orderItem.getQuantity()
        );

        component.setTotalQuantity(totalQuantity);

        component.setUnitPrice(
            source.unitPrice()
        );

        component.setTotalPrice(

            source.unitPrice().multiply(
                BigDecimal.valueOf(totalQuantity)
            )
        );

        component.setSelectedOptions(

            snapshotMapper.serializeOptions(
                source.selectedOptions()
            )
        );

        BigDecimal cost = component.getVariant() != null
            ? component.getVariant().getCostPrice()
            : component.getProduct().getCostPrice();
        component.setUnitCost(cost);
        if (cost != null) component.setTotalCost(cost.multiply(BigDecimal.valueOf(totalQuantity)));
        return component;
    }

    // ==========================================
    // SAVE ADDRESSES
    // ==========================================

    private void saveAddresses(

            Order order,

            UserAddress shippingAddress,

            UserAddress billingAddress) {

        OrderAddress shipping =
                addressMapper.toSnapshot(

                    order,

                    shippingAddress,

                    OrderAddressType.SHIPPING
                );

        OrderAddress billing =
                addressMapper.toSnapshot(

                    order,

                    billingAddress,

                    OrderAddressType.BILLING
                );

        addressRepository.saveAll(

            List.of(shipping, billing)
        );
    }
}