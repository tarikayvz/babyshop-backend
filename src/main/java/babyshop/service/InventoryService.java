package babyshop.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.inventory.*;

import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.StockMovement;
import babyshop.entity.User;

import babyshop.enums.ProductStatus;
import babyshop.enums.StockMovementType;
import babyshop.enums.StockReferenceType;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.mapper.StockMovementMapper;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.StockMovementRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.transaction.annotation.Propagation;




@Service
@RequiredArgsConstructor
public class InventoryService {

    private final FavoriteNotificationService favoriteNotificationService;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final StockMovementRepository movementRepository;

    private final UserRepository userRepository;

    private final StockMovementMapper movementMapper;

    // ==========================================
    // UPDATE STOCK
    // ==========================================

    @Transactional
    public StockResponse updateStock(

            Long productId,

            StockUpdateRequest request,

            Long adminId) {

        User admin = findAdmin(adminId);

        Product product = lockProduct(productId);

        ProductVariant variant = resolveVariant(

                product,

                request.variantId()
        );

        int previousQuantity = getQuantity(

                product,

                variant
        );

        int newQuantity = calculateNewQuantity(

                previousQuantity,

                request
        );

        // Stok değişmediyse hareket oluşturma

        if (previousQuantity == newQuantity) {

            return mapStock(product, variant);
        }

        StockMovementType movementType =
                switch (request.operation()) {

                    case INCREASE ->
                        StockMovementType.STOCK_IN;

                    case DECREASE ->
                        StockMovementType.STOCK_OUT;

                    case SET ->
                        StockMovementType.ADJUSTMENT;
                };

        applyStock(

                product,

                variant,

                newQuantity
        );

        recordMovement(

                product,

                variant,

                movementType,

                previousQuantity,

                newQuantity,

                request.reason().trim(),

                variant == null
                    ? StockReferenceType.PRODUCT
                    : StockReferenceType.VARIANT,

                variant == null
                    ? product.getId()
                    : variant.getId(),

                admin
        );

        return mapStock(product, variant);
    }

    // ==========================================
    // GET STOCK
    // ==========================================

    @Transactional(readOnly = true)
    public StockResponse getStock(

            Long productId,

            Long variantId) {

        Product product = findProduct(productId);

        if (product.isHasVariants()
                && variantId == null) {

            long totalStock = variantRepository

                    .findByProductIdAndActiveTrueOrderByIdAsc(
                            productId
                    )

                    .stream()

                    .mapToLong(
                            ProductVariant::getStockQuantity
                    )

                    .sum();

            return new StockResponse(

                    product.getId(),

                    product.getName(),

                    null,

                    product.getSku(),

                    totalStock,

                    totalStock > 0,

                    true
            );
        }

        if (variantId != null
                && !product.isHasVariants()) {

            throw badRequest(

                    "PRODUCT_HAS_NO_VARIANTS",

                    "Bu ürün varyantlı değildir."
            );
        }

        ProductVariant variant = null;

        if (variantId != null) {

            variant = variantRepository

                    .findByIdAndProductId(
                            variantId,
                            productId
                    )

                    .orElseThrow(this::variantNotFound);
        }

        return mapStock(product, variant);
    }

    // ==========================================
    // STOCK MOVEMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> getMovements(

            Long productId,

            Long variantId,

            int page,

            int size) {

        findProduct(productId);

        PageRequest pageable =
                createPageRequest(page, size);

        Page<StockMovement> movements;

        if (variantId != null) {

            variantRepository

                .findByIdAndProductId(
                        variantId,
                        productId
                )

                .orElseThrow(this::variantNotFound);

            movements = movementRepository

                    .findByProductIdAndVariantId(

                            productId,

                            variantId,

                            pageable
                    );

        } else {

            movements = movementRepository

                    .findByProductId(

                            productId,

                            pageable
                    );
        }

        return PageResponse.from(

                movements.map(
                        movementMapper::toResponse
                )
        );
    }

    // ==========================================
    // ALL STOCK MOVEMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse>
            getAllMovements(

                StockMovementType movementType,

                int page,

                int size) {

        PageRequest pageable =
                createPageRequest(page, size);

        Page<StockMovement> movements;

        if (movementType == null) {

            movements = movementRepository
                    .findAll(pageable);

        } else {

            movements = movementRepository

                    .findByMovementType(

                            movementType,

                            pageable
                    );
        }

        return PageResponse.from(

                movements.map(
                        movementMapper::toResponse
                )
        );
    }

    // ==========================================
    // LOW STOCK
    // ==========================================

    @Transactional(readOnly = true)
    public List<LowStockResponse> getLowStock(
            int threshold) {

        if (threshold < 0 || threshold > 10000) {

            throw badRequest(

                    "INVALID_STOCK_THRESHOLD",

                    "Geçersiz stok eşik değeri."
            );
        }

        List<LowStockResponse> result =
                new ArrayList<>();

        List<Product> products = productRepository

            .findByHasVariantsFalseAndStatusAndStockQuantityLessThanEqualOrderByStockQuantityAscIdAsc(

                    ProductStatus.ACTIVE,

                    threshold
            );

        for (Product product : products) {

            result.add(

                new LowStockResponse(

                    product.getId(),

                    product.getName(),

                    null,

                    product.getSku(),

                    product.getStockQuantity()
                )
            );
        }

        List<ProductVariant> variants =
                variantRepository

            .findByActiveTrueAndProduct_StatusAndStockQuantityLessThanEqualOrderByStockQuantityAscIdAsc(

                    ProductStatus.ACTIVE,

                    threshold
            );

        for (ProductVariant variant : variants) {

            result.add(

                new LowStockResponse(

                    variant.getProduct().getId(),

                    variant.getProduct().getName(),

                    variant.getId(),

                    variant.getSku(),

                    variant.getStockQuantity()
                )
            );
        }

        result.sort(

            Comparator

                .comparingInt(
                    LowStockResponse::stockQuantity
                )

                .thenComparing(
                    LowStockResponse::sku
                )
        );

        return result;
    }

    // ==========================================
    // CALCULATE NEW QUANTITY
    // ==========================================

    private int calculateNewQuantity(

            int previousQuantity,

            StockUpdateRequest request) {

        int quantity = request.quantity();

        if (quantity == 0

                && request.operation()
                    != babyshop.enums.StockOperation.SET) {

            throw badRequest(

                    "INVALID_STOCK_QUANTITY",

                    "Stok değişim miktarı sıfırdan büyük olmalıdır."
            );
        }

        long newQuantity = switch (request.operation()) {

            case INCREASE ->

                (long) previousQuantity + quantity;

            case DECREASE ->

                (long) previousQuantity - quantity;

            case SET ->

                quantity;
        };

        if (newQuantity < 0) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "INSUFFICIENT_STOCK",

                    "Yetersiz stok miktarı."
            );
        }

        if (newQuantity > Integer.MAX_VALUE) {

            throw badRequest(

                    "STOCK_LIMIT_EXCEEDED",

                    "Maksimum stok miktarı aşıldı."
            );
        }

        return (int) newQuantity;
    }

    // ==========================================
    // APPLY STOCK
    // ==========================================

    private void applyStock(

            Product product,

            ProductVariant variant,

            int newQuantity) {

        if (variant == null) {

            product.setStockQuantity(newQuantity);

            productRepository.saveAndFlush(product);

        } else {

            variant.setStockQuantity(newQuantity);

            variantRepository.saveAndFlush(variant);
        }
    }

    // ==========================================
    // RECORD MOVEMENT
    // ==========================================

    private void recordMovement(

            Product product,

            ProductVariant variant,

            StockMovementType movementType,

            int previousQuantity,

            int newQuantity,

            String reason,

            StockReferenceType referenceType,

            Long referenceId,

            User performedBy) {

        StockMovement movement = new StockMovement();

        movement.setProduct(product);

        movement.setVariant(variant);

        movement.setMovementType(movementType);

        movement.setPreviousQuantity(previousQuantity);

        movement.setNewQuantity(newQuantity);

        movement.setQuantityChange(

                newQuantity - previousQuantity
        );

        movement.setReason(reason);

        movement.setReferenceType(referenceType);

        movement.setReferenceId(referenceId);

        movement.setPerformedBy(performedBy);

        movementRepository.saveAndFlush(movement);
        if (variant == null && previousQuantity == 0 && newQuantity > 0) {
            favoriteNotificationService.backInStock(product, movement.getId());
        }
    }

    // ==========================================
    // RESOLVE VARIANT
    // ==========================================

    private ProductVariant resolveVariant(

            Product product,

            Long variantId) {

        if (product.isHasVariants()) {

            if (variantId == null) {

                throw badRequest(

                        "VARIANT_REQUIRED",

                        "Varyantlı ürün için varyant seçilmelidir."
                );
            }

            return variantRepository

                .findByIdAndProductIdForUpdate(

                        variantId,

                        product.getId()
                )

                .orElseThrow(this::variantNotFound);
        }

        if (variantId != null) {

            throw badRequest(

                    "PRODUCT_HAS_NO_VARIANTS",

                    "Bu ürün varyantlı değildir."
            );
        }

        return null;
    }

    // ==========================================
    // GET QUANTITY
    // ==========================================

    private int getQuantity(

            Product product,

            ProductVariant variant) {

        return variant == null

                ? product.getStockQuantity()

                : variant.getStockQuantity();
    }

    // ==========================================
    // MAP STOCK
    // ==========================================

    private StockResponse mapStock(

            Product product,

            ProductVariant variant) {

        int quantity = getQuantity(product, variant);

        boolean inStock = quantity > 0

                && (variant == null || variant.isActive());

        return new StockResponse(

                product.getId(),

                product.getName(),

                variant == null
                    ? null
                    : variant.getId(),

                variant == null
                    ? product.getSku()
                    : variant.getSku(),

                quantity,

                inStock,

                product.isHasVariants()
        );
    }

    // ==========================================
    // FIND ADMIN
    // ==========================================

    private User findAdmin(Long adminId) {

        User admin = userRepository.findById(adminId)

                .orElseThrow(() -> new ApiException(

                        HttpStatus.UNAUTHORIZED,

                        "USER_NOT_FOUND",

                        "Kullanıcı bulunamadı."
                ));

        if (!admin.isActive()

                || admin.getRole() != UserRole.ADMIN) {

            throw new ApiException(

                    HttpStatus.FORBIDDEN,

                    "ADMIN_ACCESS_REQUIRED",

                    "Bu işlem için admin yetkisi gereklidir."
            );
        }

        return admin;
    }

    // ==========================================
    // PRODUCT HELPERS
    // ==========================================

    private Product findProduct(Long productId) {

        return productRepository.findById(productId)

                .orElseThrow(this::productNotFound);
    }

    private Product lockProduct(Long productId) {

        return productRepository

                .findByIdForUpdate(productId)

                .orElseThrow(this::productNotFound);
    }

    // ==========================================
    // PAGINATION
    // ==========================================

    private PageRequest createPageRequest(

            int page,

            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw badRequest(

                    "INVALID_PAGINATION",

                    "Geçersiz sayfalama parametreleri."
            );
        }

        return PageRequest.of(

                page,

                size,

                Sort.by(

                    Sort.Order.desc("createdAt"),

                    Sort.Order.desc("id")
                )
        );
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException productNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "PRODUCT_NOT_FOUND",

                "Ürün bulunamadı."
        );
    }

    private ApiException variantNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "VARIANT_NOT_FOUND",

                "Ürün varyantı bulunamadı."
        );
    }

    private ApiException badRequest(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.BAD_REQUEST,

                code,

                message
        );
    }
    @Transactional(
    	    propagation = org.springframework.transaction.annotation
    	        .Propagation.MANDATORY
    	)
    	public void recordInitialStock(

    	        Product product,

    	        ProductVariant variant) {

    	    int quantity = getQuantity(product, variant);

    	    if (quantity == 0) {

    	        return;
    	    }

    	    recordMovement(

    	            product,

    	            variant,

    	            StockMovementType.INITIAL_STOCK,

    	            0,

    	            quantity,

    	            "Başlangıç stok kaydı",

    	            variant == null
    	                ? StockReferenceType.PRODUCT
    	                : StockReferenceType.VARIANT,

    	            variant == null
    	                ? product.getId()
    	                : variant.getId(),

    	            getCurrentAdmin()
    	    );
    	}
    @Transactional(
    	    propagation = org.springframework.transaction.annotation
    	        .Propagation.MANDATORY
    	)
    	public void recordStockAdjustment(

    	        Product product,

    	        ProductVariant variant,

    	        int previousQuantity,

    	        int newQuantity,

    	        String reason) {

    	    if (previousQuantity == newQuantity) {

    	        return;
    	    }

    	    recordMovement(

    	            product,

    	            variant,

    	            StockMovementType.ADJUSTMENT,

    	            previousQuantity,

    	            newQuantity,

    	            reason,

    	            variant == null
    	                ? StockReferenceType.PRODUCT
    	                : StockReferenceType.VARIANT,

    	            variant == null
    	                ? product.getId()
    	                : variant.getId(),

    	            getCurrentAdmin()
    	    );
    	}
    private User getCurrentAdmin() {

        Authentication authentication =
                SecurityContextHolder
                    .getContext()
                    .getAuthentication();

        if (authentication == null

                || !authentication.isAuthenticated()

                || !(authentication.getPrincipal()
                        instanceof Jwt jwt)) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "AUTHENTICATION_REQUIRED",

                    "Kimlik doğrulaması gereklidir."
            );
        }

        return findAdmin(

                Long.valueOf(jwt.getSubject())
        );
    }
    
 // ==========================================
 // RECORD ORDER STOCK MOVEMENT
 // ==========================================

 @Transactional(propagation = Propagation.MANDATORY)
 public void recordOrderStockMovement(

         Product product,

         ProductVariant variant,

         StockMovementType movementType,

         int previousQuantity,

         int newQuantity,

         Long orderId,

         String reason) {

     if (orderId == null || orderId <= 0) {

         throw new IllegalArgumentException(
             "Siparis ID zorunludur"
         );
     }

     if (previousQuantity < 0 || newQuantity < 0) {

         throw new IllegalArgumentException(
             "Stok miktari negatif olamaz"
         );
     }

     switch (movementType) {

         case ORDER_RESERVATION -> {

             if (newQuantity >= previousQuantity) {

                 throw new IllegalArgumentException(
                     "Rezervasyon stok miktarini azaltmalidir"
                 );
             }
         }

         case STOCK_OUT -> {
             if (newQuantity >= previousQuantity) {
                 throw new IllegalArgumentException(
                     "Siparis stok cikisi miktari azaltmalidir"
                 );
             }
         }

         case ORDER_RELEASE, ORDER_RETURN -> {

             if (newQuantity <= previousQuantity) {

                 throw new IllegalArgumentException(
                     "Stok iadesi miktari artirmalidir"
                 );
             }
         }

         default -> throw new IllegalArgumentException(
             "Gecersiz siparis stok hareketi"
         );
     }

     recordMovement(

         product,

         variant,

         movementType,

         previousQuantity,

         newQuantity,

         reason,

         StockReferenceType.ORDER,

         orderId,

         null
     );
 }
}