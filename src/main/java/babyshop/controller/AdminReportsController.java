package babyshop.controller;

import babyshop.repository.UserRepository;
import babyshop.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.*;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/reports")
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class AdminReportsController {
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private static final ZoneId ZONE=ZoneId.of("Europe/Istanbul");
    private static final String CAPTURED="p.currency='TRY' AND p.paid_at IS NOT NULL AND p.status IN ('SUCCEEDED','REFUND_PENDING','PARTIALLY_REFUNDED','REFUNDED')";
    private record Range(LocalDate from, LocalDate to, OffsetDateTime start, OffsetDateTime end) {}
    private void authorize(Jwt jwt) {
        var user=users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied"));
        if(!user.isActive() || !user.getRole().name().equals("ADMIN")) throw new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied");
    }
    private Range range(LocalDate from,LocalDate to) {
        if(to==null) to=LocalDate.now(ZONE);
        if(from==null) from=to.minusDays(29);
        if(from.isAfter(to)||from.isBefore(LocalDate.of(2000,1,1))||to.isAfter(LocalDate.of(2100,12,31))||java.time.temporal.ChronoUnit.DAYS.between(from,to)>365)
            throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_DATE_RANGE","Date range must contain 1 to 366 days");
        return new Range(from,to,from.atStartOfDay(ZONE).toOffsetDateTime(),to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime());
    }
    private void limit(int n){if(n<1||n>100) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_LIMIT","Limit must be 1 to 100");}
    private Map<String,Object> response(Range r,List<Map<String,Object>> rows){return Map.of("from",r.from(),"to",r.to(),"currency","TRY","rows",rows);}
    @GetMapping("/sales")
    public Map<String,Object> sales(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        authorize(jwt);var r=range(from,to);
        return response(r,jdbc.queryForList("""
            SELECT (created_at AT TIME ZONE 'Europe/Istanbul')::date AS day,
                   count(*) AS order_count,
                   count(*) FILTER (WHERE paid_at IS NOT NULL) AS paid_order_count,
                   count(*) FILTER (WHERE status IN ('CANCELLED','EXPIRED')) AS cancelled_or_expired_count
            FROM orders WHERE created_at>=? AND created_at<? AND currency='TRY'
            GROUP BY 1 ORDER BY 1
            """,r.start(),r.end()));
    }
    @GetMapping("/revenue")
    public Map<String,Object> revenue(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        authorize(jwt);var r=range(from,to);
        var rows=jdbc.queryForList("""
            WITH events AS (
                SELECT (p.paid_at AT TIME ZONE 'Europe/Istanbul')::date AS day,p.amount AS gross,0::numeric AS refunds
                FROM payments p WHERE %s AND p.paid_at>=? AND p.paid_at<?
                UNION ALL
                SELECT (f.completed_at AT TIME ZONE 'Europe/Istanbul')::date,0::numeric,f.amount
                FROM payment_refunds f WHERE f.status='SUCCEEDED' AND f.currency='TRY' AND f.completed_at>=? AND f.completed_at<?
            ) SELECT day,sum(gross) AS gross_collected,sum(refunds) AS refunded_amount,sum(gross)-sum(refunds) AS net_collected
            FROM events GROUP BY day ORDER BY day
            """.formatted(CAPTURED),r.start(),r.end(),r.start(),r.end());
        return response(r,rows);
    }
    @GetMapping("/products")
    public Map<String,Object> products(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="20") int limit){
        authorize(jwt);var r=range(from,to);limit(limit);
        return response(r,jdbc.queryForList("""
            SELECT i.product_id,i.variant_id,i.name,i.sku,sum(i.quantity) AS sold_quantity,sum(i.total_price) AS gross_line_total
            FROM order_items i JOIN orders o ON o.id=i.order_id
            WHERE i.item_type='PRODUCT' AND o.currency='TRY' AND o.paid_at>=? AND o.paid_at<?
            GROUP BY i.product_id,i.variant_id,i.name,i.sku ORDER BY sold_quantity DESC,i.product_id,i.variant_id,i.name,i.sku LIMIT ?
            """,r.start(),r.end(),limit));
    }
    @GetMapping("/customers")
    public Map<String,Object> customers(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,@RequestParam(defaultValue="20") int limit){
        authorize(jwt);var r=range(from,to);limit(limit);
        return response(r,jdbc.queryForList("""
            SELECT o.user_id,count(DISTINCT o.id) AS paid_order_count,sum(p.amount) AS gross_collected,
                   sum(p.refunded_amount) AS lifetime_refunds_for_payments,sum(p.amount-p.refunded_amount) AS net_for_payments
            FROM payments p JOIN orders o ON o.id=p.order_id WHERE %s AND p.paid_at>=? AND p.paid_at<?
            GROUP BY o.user_id ORDER BY net_for_payments DESC,o.user_id LIMIT ?
            """.formatted(CAPTURED),r.start(),r.end(),limit));
    }

    @GetMapping("/breakdown")
    public Map<String,Object> breakdown(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        authorize(jwt);var r=range(from,to);
        return response(r,jdbc.queryForList("""
            SELECT i.item_type,sum(i.quantity) AS sold_quantity,sum(i.total_price) AS gross_line_total
            FROM order_items i JOIN orders o ON o.id=i.order_id
            WHERE o.currency='TRY' AND o.paid_at>=? AND o.paid_at<?
            GROUP BY i.item_type ORDER BY i.item_type
            """,r.start(),r.end()));
    }
    @GetMapping("/charges")
    public Map<String,Object> charges(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){
        authorize(jwt);var r=range(from,to);
        return response(r,jdbc.queryForList("""
            SELECT count(*) AS paid_orders,coalesce(sum(total_price),0) AS order_total,
            coalesce(sum(shipping_fee),0) AS shipping_fee,coalesce(sum(discount_amount),0) AS discount_amount,
            coalesce(sum(packaging_fee),0) AS packaging_fee
            FROM orders WHERE currency='TRY' AND paid_at>=? AND paid_at<?
            """,r.start(),r.end()));
    }

    public record CostRequest(@jakarta.validation.constraints.DecimalMin("0.00")
        @jakarta.validation.constraints.Digits(integer=10,fraction=2) java.math.BigDecimal costPrice) {}

    @PutMapping("/costs/{kind}/{id}")
    @Transactional
    public void setCost(@AuthenticationPrincipal Jwt jwt, @PathVariable String kind,
            @PathVariable Long id, @jakarta.validation.Valid @RequestBody CostRequest request) {
        authorize(jwt);
        String table = switch(kind) {
            case "product" -> "products";
            case "variant" -> "product_variants";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_KIND","Invalid cost type");
        };
        if (jdbc.update("UPDATE "+table+" SET cost_price=?, updated_at=now() WHERE id=?",request.costPrice(),id)==0)
            throw new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND","Product not found");
    }

    @GetMapping("/costs")
    public List<Map<String,Object>> costs(@AuthenticationPrincipal Jwt jwt) {
        authorize(jwt);
        return jdbc.queryForList("""
            SELECT 'product' AS kind,id,name,sku,cost_price,stock_quantity,coalesce(sale_price,price) AS effective_price
            FROM products WHERE status='ACTIVE' AND NOT has_variants
            UNION ALL
            SELECT 'variant',v.id,p.name,v.sku,v.cost_price,v.stock_quantity,coalesce(v.sale_price,v.price)
            FROM product_variants v JOIN products p ON p.id=v.product_id
            WHERE v.active AND p.status='ACTIVE' AND p.has_variants
            ORDER BY name,sku
            """);
    }

    @GetMapping("/cost-coverage")
    public Map<String,Object> costCoverage(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        authorize(jwt); var r=range(from,to);
        return response(r,jdbc.queryForList("""
            SELECT count(*) AS line_count,
                count(*) FILTER (WHERE i.total_cost IS NULL) AS unknown_cost_lines,
                sum(i.total_cost) AS known_cost_total,
                sum(i.total_price-i.packaging_fee) FILTER (WHERE i.total_cost IS NOT NULL) AS known_merchandise_revenue
            FROM order_items i JOIN orders o ON o.id=i.order_id
            WHERE o.currency='TRY' AND o.paid_at>=? AND o.paid_at<?
            """,r.start(),r.end()));
    }

    private static final String PROFIT_CTE = """
        WITH selected AS (
          SELECT o.id, EXISTS (
            SELECT 1 FROM payments p JOIN payment_refunds f ON f.payment_id=p.id
            WHERE p.order_id=o.id AND f.status='SUCCEEDED' AND f.currency='TRY'
          ) AS refunded,
          EXISTS (SELECT 1 FROM order_items x WHERE x.order_id=o.id AND x.total_cost IS NULL) AS unknown_cost
          FROM orders o WHERE o.currency='TRY' AND o.paid_at>=? AND o.paid_at<?
        ), lines AS (
          SELECT i.*, s.refunded, s.unknown_cost,
            i.total_price-i.packaging_fee AS merchandise,
            CASE WHEN i.item_type='PRODUCT' THEN coalesce(c.name,'Kategorisiz')
                 WHEN i.item_type='GIFT_BOX' THEN 'Hazır hediye kutusu'
                 ELSE 'Özel hediye kutusu' END AS category
          FROM selected s JOIN order_items i ON i.order_id=s.id
          LEFT JOIN products p ON p.id=i.product_id LEFT JOIN categories c ON c.id=p.category_id
        )
        """;
    private static final String PROFIT_FIELDS = """
        count(*) AS line_count,
        coalesce(sum(quantity),0) AS quantity,
        coalesce(sum(merchandise),0) AS merchandise_revenue,
        count(*) FILTER (WHERE refunded) AS refunded_lines,
        count(*) FILTER (WHERE unknown_cost AND NOT refunded) AS unknown_cost_lines,
        count(*) FILTER (WHERE NOT refunded AND NOT unknown_cost) AS eligible_lines,
        coalesce(sum(merchandise) FILTER (WHERE NOT refunded AND NOT unknown_cost),0) AS eligible_revenue,
        coalesce(sum(total_cost) FILTER (WHERE NOT refunded AND NOT unknown_cost),0) AS eligible_cost,
        sum(merchandise-total_cost) FILTER (WHERE NOT refunded AND NOT unknown_cost) AS gross_profit
        """;
    private Map<String,List<Map<String,Object>>> profitData(Range r) {
        var result = new LinkedHashMap<String,List<Map<String,Object>>>();
        result.put("summary",jdbc.queryForList(PROFIT_CTE+" SELECT "+PROFIT_FIELDS+" FROM lines",r.start(),r.end()));
        result.put("products",jdbc.queryForList(PROFIT_CTE+" SELECT name,sku,item_type,"+PROFIT_FIELDS+" FROM lines GROUP BY name,sku,item_type ORDER BY merchandise_revenue DESC",r.start(),r.end()));
        result.put("categories",jdbc.queryForList(PROFIT_CTE+" SELECT category,"+PROFIT_FIELDS+" FROM lines GROUP BY category ORDER BY merchandise_revenue DESC",r.start(),r.end()));
        result.put("boxes",jdbc.queryForList(PROFIT_CTE+" SELECT item_type,"+PROFIT_FIELDS+" FROM lines WHERE item_type IN ('GIFT_BOX','CUSTOM_GIFT_BOX') GROUP BY item_type ORDER BY item_type",r.start(),r.end()));
        result.put("stock",jdbc.queryForList("""
            SELECT 'product' AS kind,id,name,sku,stock_quantity,cost_price,
              stock_quantity*cost_price AS stock_cost,stock_quantity*coalesce(sale_price,price) AS stock_value
            FROM products WHERE status='ACTIVE' AND NOT has_variants
            UNION ALL
            SELECT 'variant',v.id,p.name,v.sku,v.stock_quantity,v.cost_price,
              v.stock_quantity*v.cost_price,v.stock_quantity*coalesce(v.sale_price,v.price)
            FROM product_variants v JOIN products p ON p.id=v.product_id
            WHERE v.active AND p.status='ACTIVE' AND p.has_variants ORDER BY stock_quantity,name,sku
            """));
        result.put("refunds",jdbc.queryForList("""
            SELECT (f.completed_at AT TIME ZONE 'Europe/Istanbul')::date AS day,
              count(*) AS refund_count,sum(f.amount) AS refund_amount
            FROM payment_refunds f WHERE f.status='SUCCEEDED' AND f.currency='TRY'
              AND f.completed_at>=? AND f.completed_at<? GROUP BY 1 ORDER BY 1
            """,r.start(),r.end()));
        return result;
    }
    @GetMapping("/profitability")
    public Map<String,Object> profitability(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        authorize(jwt); var r=range(from,to);
        return Map.of("from",r.from(),"to",r.to(),"currency","TRY","reports",profitData(r));
    }
    @GetMapping("/profitability/xlsx")
    public org.springframework.http.ResponseEntity<byte[]> profitExcel(@AuthenticationPrincipal Jwt jwt,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) throws java.io.IOException {
        authorize(jwt); var r=range(from,to);
        try(var workbook=new org.apache.poi.xssf.usermodel.XSSFWorkbook(); var out=new java.io.ByteArrayOutputStream()) {
            var notes=workbook.createSheet("Notlar");
            String[] info={"Dönem: "+r.from()+" / "+r.to(),"TRY","Kâr yalnızca iadesiz ve tüm maliyetleri bilinen siparişleri kapsar.",
                "İadeler işlem tarihine göre; kâr kapsamı sipariş ödeme tarihine ve mevcut iade durumuna göre belirlenir.",
                "Kategori güncel ürün kategorisidir. Stok güncel durumdur.",
                "Vergi, komisyon, kargo ve ambalaj giderleri dahil değildir."};
            for(int i=0;i<info.length;i++) notes.createRow(i).createCell(0).setCellValue(info[i]);
            notes.setColumnWidth(0, 24000);
            var header=workbook.createCellStyle(); var font=workbook.createFont(); font.setBold(true); header.setFont(font);
            for(var entry:profitData(r).entrySet()){
                var sheet=workbook.createSheet(entry.getKey()); var rows=entry.getValue();
                if(rows.isEmpty()) {sheet.createRow(0).createCell(0).setCellValue("Kayıt yok"); continue;}
                var keys=new ArrayList<>(rows.getFirst().keySet()); var h=sheet.createRow(0);
                for(int j=0;j<keys.size();j++){var cell=h.createCell(j);cell.setCellValue(keys.get(j));cell.setCellStyle(header);sheet.setColumnWidth(j,6500);}
                int index=1;
                for(var values:rows){var row=sheet.createRow(index++);for(int j=0;j<keys.size();j++){
                    Object value=values.get(keys.get(j));var cell=row.createCell(j);
                    if(value instanceof Number n)cell.setCellValue(n.doubleValue());else if(value!=null)cell.setCellValue(value.toString());
                }}
                sheet.createFreezePane(0,1);
            }
            workbook.write(out);
            return org.springframework.http.ResponseEntity.ok()
                .header("Content-Disposition","attachment; filename=profitability-"+r.from()+"-"+r.to()+".xlsx")
                .contentType(org.springframework.http.MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(out.toByteArray());
        }
    }

}
