INSERT INTO stock_movements (

    product_id,
    variant_id,
    movement_type,
    quantity_change,
    previous_quantity,
    new_quantity,
    reason,
    reference_type,
    reference_id,
    performed_by

)

SELECT

    p.id,
    NULL,
    'INITIAL_STOCK',
    p.stock_quantity,
    0,
    p.stock_quantity,
    'Mevcut ürün başlangıç stok kaydı',
    'PRODUCT',
    p.id,
    NULL

FROM products p

WHERE p.has_variants = FALSE

AND p.stock_quantity > 0

AND NOT EXISTS (

    SELECT 1

    FROM stock_movements sm

    WHERE sm.product_id = p.id

    AND sm.variant_id IS NULL
);


INSERT INTO stock_movements (

    product_id,
    variant_id,
    movement_type,
    quantity_change,
    previous_quantity,
    new_quantity,
    reason,
    reference_type,
    reference_id,
    performed_by

)

SELECT

    v.product_id,
    v.id,
    'INITIAL_STOCK',
    v.stock_quantity,
    0,
    v.stock_quantity,
    'Mevcut varyant başlangıç stok kaydı',
    'VARIANT',
    v.id,
    NULL

FROM product_variants v

WHERE v.stock_quantity > 0

AND NOT EXISTS (

    SELECT 1

    FROM stock_movements sm

    WHERE sm.variant_id = v.id
);