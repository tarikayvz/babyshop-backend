package babyshop.service;

import java.math.BigDecimal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.CreateExchangeRequest;
import babyshop.dto.returns.ExchangeItemRequest;
import babyshop.dto.returns.ExchangeResponse;

import babyshop.entity.OrderItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.ReturnItem;
import babyshop.entity.ReturnRequest;
import babyshop.entity.ShippingCarrier;
import babyshop.entity.User;

import babyshop.enums.ExchangeStatus;
import babyshop.enums.ProductStatus;
import babyshop.enums.ReturnType;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnHistorySource;
import babyshop.enums.StockMovementType;

import babyshop.exception.ApiException;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnExchangeRepository;
import babyshop.repository.ShippingCarrierRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnExchangeService {

    private final ReturnAccessService accessService;

    private final ReturnStateMachine stateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final ReturnExchangeRepository exchangeRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final ShippingCarrierRepository carrierRepository;

    private final InventoryService inventoryService;

    private final ReturnHistoryService historyService;

    private final EntityManager entityManager;

    // ==========================================
    // CREATE AND DISPATCH EXCHANGE
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExchangeResponse createExchange(

            Long adminId,

            Long returnId,

            CreateExchangeRequest request) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        if (returnRequest.getReturnType()
                != ReturnType.EXCHANGE) {

            throw conflict(

                    "INVALID_EXCHANGE_TYPE",

                    "Bu talep urun degisimi talebi degil"
            );
        }

        if (exchangeRepository.findByReturnId(
                returnId).isPresent()) {

            throw conflict(

                    "EXCHANGE_ALREADY_EXISTS",

                    "Bu iade icin degisim zaten olusturuldu"
            );
        }

        if (returnRequest.getStatus()
                != ReturnStatus.EXCHANGE_PENDING) {

            throw conflict(

                    "RETURN_NOT_EXCHANGE_PENDING",

                    "Iade degisim islemine uygun degil"
            );
        }

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(returnId)

                .stream()

                .filter(item -> item.getStatus()
                        == ReturnItemStatus.ACCEPTED)

                .toList();

        Map<Long, ExchangeItemRequest> selections =
                validateSelections(items, request.items());

        ShippingCarrier carrier = carrierRepository

                .findByIdForUpdate(request.carrierId())

                .orElseThrow(() -> notFound(

                        "SHIPPING_CARRIER_NOT_FOUND",

                        "Kargo firmasi bulunamadi"
                ));

        if (!carrier.isActive()) {

            throw conflict(

                    "SHIPPING_CARRIER_INACTIVE",

                    "Kargo firmasi aktif degil"
            );
        }

        // Urunleri ve varyantlari sabit sirayla kilitle.

        Map<Long, Product> products =
                lockProducts(items);

        Map<Long, ProductVariant> variants =
                lockVariants(items, selections);

        List<Replacement> replacements =
                new ArrayList<>();

        for (ReturnItem item : items) {

            OrderItem original = item.getOrderItem();

            Product product = products.get(
                    original.getProduct().getId()
            );

            ExchangeItemRequest selection =
                    selections.get(item.getId());

            Long variantId =
                    selection.replacementVariantId();

            if (variantId == null
                    && original.getVariant() != null) {

                variantId = original.getVariant().getId();
            }

            ProductVariant replacementVariant =
                    variantId == null

                    ? null

                    : variants.get(variantId);

            validateReplacement(

                    original,

                    product,

                    replacementVariant,

                    variants
            );

            replacements.add(new Replacement(

                    item,

                    product,

                    replacementVariant,

                    item.getReceivedQuantity()
            ));
        }

        String exchangeNumber =
                generateExchangeNumber();

        Long exchangeId =
                exchangeRepository.createExchange(

                        returnId,

                        exchangeNumber,

                        carrier.getName(),

                        request.trackingNumber()
                );

        for (Replacement replacement : replacements) {

            decreaseStock(

                    replacement,

                    returnRequest.getOrder().getId(),

                    exchangeNumber
            );

            Product product = replacement.product();

            ProductVariant variant = replacement.variant();

            exchangeRepository.createItem(

                    exchangeId,

                    replacement.item().getId(),

                    product.getId(),

                    variant == null
                            ? null
                            : variant.getId(),

                    product.getName(),

                    variant == null
                            ? product.getSku()
                            : variant.getSku(),

                    replacement.quantity()
            );
        }

        changeStatus(

                returnRequest,

                ReturnStatus.EXCHANGED,

                "Degisim urunleri kargoya verildi",

                admin
        );

        return findExchange(returnId);
    }

    // ==========================================
    // COMPLETE EXCHANGE DELIVERY
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ExchangeResponse completeExchange(

            Long adminId,

            Long returnId) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest request =
                accessService.lockAdminReturn(returnId);

        ExchangeResponse exchange =
                findExchange(returnId);

        if (request.getStatus()
                    == ReturnStatus.COMPLETED

                && exchange.status()
                    == ExchangeStatus.DELIVERED) {

            return exchange;
        }

        if (request.getStatus()
                != ReturnStatus.EXCHANGED) {

            throw conflict(

                    "INVALID_EXCHANGE_STATUS",

                    "Degisim tamamlanmaya uygun degil"
            );
        }

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(returnId);

        if (exchangeRepository.markDelivered(
                exchange.id()) != 1) {

            throw conflict(

                    "EXCHANGE_DELIVERY_FAILED",

                    "Degisim teslimati guncellenemedi"
            );
        }

        for (ReturnItem item : items) {

            if (item.getStatus()
                    == ReturnItemStatus.ACCEPTED) {

                item.setStatus(
                        ReturnItemStatus.COMPLETED
                );
            }
        }

        itemRepository.saveAll(items);

        request.setCompletedAt(Instant.now());

        changeStatus(

                request,

                ReturnStatus.COMPLETED,

                "Degisim urunleri teslim edildi",

                admin
        );

        return findExchange(returnId);
    }

    // ==========================================
    // CUSTOMER QUERY
    // ==========================================

    @Transactional(readOnly = true)
    public ExchangeResponse getCustomerExchange(

            Long userId,

            Long returnId) {

        // Yetki ve sahiplik kontrolu icin mevcut servis.

        returnQueryService.getCustomerReturn(

                userId,

                returnId
        );

        return findExchange(returnId);
    }

    // ==========================================
    // ADMIN QUERY
    // ==========================================

    @Transactional(readOnly = true)
    public ExchangeResponse getAdminExchange(

            Long adminId,

            Long returnId) {

        returnQueryService.getAuthorizedAdminReturn(

                adminId,

                returnId
        );

        return findExchange(returnId);
    }

    private final ReturnQueryService returnQueryService;

    // ==========================================
    // PRODUCT LOCKING
    // ==========================================

    private Map<Long, Product> lockProducts(
            List<ReturnItem> items) {

        Map<Long, Product> result = new HashMap<>();

        List<Long> ids = items.stream()

                .map(item -> item.getOrderItem()
                        .getProduct().getId())

                .distinct()

                .sorted()

                .toList();

        for (Long id : ids) {

            Product product = productRepository

                    .findByIdForUpdate(id)

                    .orElseThrow(() -> notFound(

                            "PRODUCT_NOT_FOUND",

                            "Degisim urunu bulunamadi"
                    ));

            entityManager.refresh(

                    product,

                    LockModeType.PESSIMISTIC_WRITE
            );

            result.put(id, product);
        }

        return result;
    }

    // ==========================================
    // VARIANT LOCKING
    // ==========================================

    private Map<Long, ProductVariant> lockVariants(

            List<ReturnItem> items,

            Map<Long, ExchangeItemRequest> selections) {

        Map<Long, Long> variantProducts =
                new HashMap<>();

        for (ReturnItem item : items) {

            OrderItem original = item.getOrderItem();

            Long productId =
                    original.getProduct().getId();

            if (original.getVariant() != null) {

                registerVariant(

                        variantProducts,

                        original.getVariant().getId(),

                        productId
                );
            }

            Long replacementId = selections

                    .get(item.getId())

                    .replacementVariantId();

            if (replacementId != null) {

                registerVariant(

                        variantProducts,

                        replacementId,

                        productId
                );
            }
        }

        Map<Long, ProductVariant> result =
                new HashMap<>();

        for (Long variantId : variantProducts.keySet()

                .stream()

                .sorted()

                .toList()) {

            ProductVariant variant = variantRepository

                    .findByIdAndProductIdForUpdate(

                            variantId,

                            variantProducts.get(variantId)
                    )

                    .orElseThrow(() -> notFound(

                            "EXCHANGE_VARIANT_NOT_FOUND",

                            "Degisim varyanti bulunamadi"
                    ));

            entityManager.refresh(

                    variant,

                    LockModeType.PESSIMISTIC_WRITE
            );

            result.put(variantId, variant);
        }

        return result;
    }

    private void registerVariant(

            Map<Long, Long> variants,

            Long variantId,

            Long productId) {

        Long existing = variants.putIfAbsent(

                variantId,

                productId
        );

        if (existing != null
                && !existing.equals(productId)) {

            throw conflict(

                    "INVALID_EXCHANGE_VARIANT",

                    "Varyant urun bilgisi uyusmuyor"
            );
        }
    }

    // ==========================================
    // VALIDATE REPLACEMENT
    // ==========================================

    private void validateReplacement(

            OrderItem original,

            Product product,

            ProductVariant replacement,

            Map<Long, ProductVariant> variants) {

        if (product.getStatus()
                != ProductStatus.ACTIVE) {

            throw conflict(

                    "EXCHANGE_PRODUCT_INACTIVE",

                    "Degisim urunu aktif degil"
            );
        }

        if (replacement != null) {

            if (!replacement.isActive()

                    || !replacement.getProduct().getId()
                            .equals(product.getId())) {

                throw conflict(

                        "INVALID_EXCHANGE_VARIANT",

                        "Degisim varyanti uygun degil"
                );
            }
        }

        if (product.isHasVariants()
                && replacement == null) {

            throw conflict(

                    "EXCHANGE_VARIANT_REQUIRED",

                    "Degisim varyanti belirtilmeli"
            );
        }

        if (!product.isHasVariants()
                && replacement != null) {

            throw conflict(

                    "EXCHANGE_VARIANT_NOT_ALLOWED",

                    "Bu urun varyantli degil"
            );
        }

        Long originalVariantId =
                original.getVariant() == null

                ? null

                : original.getVariant().getId();

        Long replacementVariantId =
                replacement == null

                ? null

                : replacement.getId();

        // Ayni urun ve varyant degisiminde
        // sonradan olusan fiyat farki uygulanmaz.

        if (Objects.equals(

                originalVariantId,

                replacementVariantId)) {

            return;
        }

        ProductVariant originalVariant =
                originalVariantId == null

                ? null

                : variants.get(originalVariantId);

        BigDecimal originalPrice =
                effectivePrice(product, originalVariant);

        BigDecimal replacementPrice =
                effectivePrice(product, replacement);

        if (originalPrice.compareTo(
                replacementPrice) != 0) {

            throw conflict(

                    "EXCHANGE_PRICE_DIFFERENCE",

                    "Fiyat farki olan degisim desteklenmiyor"
            );
        }
    }

    private BigDecimal effectivePrice(

            Product product,

            ProductVariant variant) {

        if (variant != null) {

            if (variant.getSalePrice() != null) {

                return variant.getSalePrice();
            }

            if (variant.getPrice() != null) {

                return variant.getPrice();
            }
        }

        return product.getSalePrice() != null

                ? product.getSalePrice()

                : product.getPrice();
    }

    // ==========================================
    // STOCK MANAGEMENT
    // ==========================================

    private void decreaseStock(

            Replacement replacement,

            Long orderId,

            String exchangeNumber) {

        Product product = replacement.product();

        ProductVariant variant = replacement.variant();

        int quantity = replacement.quantity();

        int previousStock = variant == null

                ? product.getStockQuantity()

                : variant.getStockQuantity();

        if (quantity <= 0 || previousStock < quantity) {

            throw conflict(

                    "EXCHANGE_INSUFFICIENT_STOCK",

                    "Degisim urunu icin yeterli stok yok"
            );
        }

        int newStock = previousStock - quantity;

        if (variant == null) {

            product.setStockQuantity(newStock);

            productRepository.save(product);

        } else {

            variant.setStockQuantity(newStock);

            variantRepository.save(variant);
        }

        inventoryService.recordOrderStockMovement(

                product,

                variant,

                StockMovementType.STOCK_OUT,

                previousStock,

                newStock,

                orderId,

                "Urun degisimi: " + exchangeNumber
        );
    }

    // ==========================================
    // REQUEST VALIDATION
    // ==========================================

    private Map<Long, ExchangeItemRequest>
            validateSelections(

                    List<ReturnItem> items,

                    List<ExchangeItemRequest> selections) {

        if (items.isEmpty()
                || selections == null

                || items.size() != selections.size()) {

            throw conflict(

                    "INVALID_EXCHANGE_ITEMS",

                    "Tum kabul edilen kalemler belirtilmeli"
            );
        }

        Map<Long, ExchangeItemRequest> result =
                new HashMap<>();

        for (ExchangeItemRequest selection : selections) {

            if (selection == null
                    || selection.returnItemId() == null

                    || result.putIfAbsent(

                            selection.returnItemId(),

                            selection
                    ) != null) {

                throw conflict(

                        "DUPLICATE_EXCHANGE_ITEM",

                        "Gecersiz veya tekrar eden degisim kalemi"
                );
            }
        }

        for (ReturnItem item : items) {

            OrderItem original = item.getOrderItem();

            if (!result.containsKey(item.getId())) {

                throw conflict(

                        "EXCHANGE_ITEM_NOT_FOUND",

                        "Degisim kalemi eksik"
                );
            }

            if (!"PRODUCT".equals(
                    original.getItemType().name())

                    || original.getProduct() == null) {

                throw conflict(

                        "GIFT_BOX_EXCHANGE_NOT_SUPPORTED",

                        "Hediye kutusu degisimi henuz desteklenmiyor"
                );
            }

            if (item.getReceivedQuantity() <= 0) {

                throw conflict(

                        "INVALID_EXCHANGE_QUANTITY",

                        "Degisim miktari gecersiz"
                );
            }
        }

        return result;
    }

    // ==========================================
    // STATUS MANAGEMENT
    // ==========================================

    private void changeStatus(

            ReturnRequest request,

            ReturnStatus targetStatus,

            String description,

            User admin) {

        ReturnStatus previousStatus =
                request.getStatus();

        stateMachine.validateTransition(

                previousStatus,

                targetStatus
        );

        request.setStatus(targetStatus);

        returnRepository.saveAndFlush(request);

        historyService.record(

                request,

                previousStatus,

                targetStatus,

                description,

                ReturnHistorySource.ADMIN,

                admin
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private ExchangeResponse findExchange(Long returnId) {

        return exchangeRepository

                .findByReturnId(returnId)

                .orElseThrow(() -> notFound(

                        "EXCHANGE_NOT_FOUND",

                        "Degisim kaydi bulunamadi"
                ));
    }

    private String generateExchangeNumber() {

        String date = LocalDate.now(

                ZoneId.of("Europe/Istanbul")

        ).format(DateTimeFormatter.BASIC_ISO_DATE);

        return "EXC-"

                + date

                + "-"

                + UUID.randomUUID()

                        .toString()

                        .replace("-", "")

                        .toUpperCase(java.util.Locale.ROOT);
    }

    private ApiException conflict(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.CONFLICT,

                code,

                message
        );
    }

    private ApiException notFound(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                code,

                message
        );
    }

    private record Replacement(

            ReturnItem item,

            Product product,

            ProductVariant variant,

            int quantity

    ) {
    }
}