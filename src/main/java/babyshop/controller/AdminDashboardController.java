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
import java.util.*;
import java.math.BigDecimal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/dashboard")
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class AdminDashboardController {
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private void authorize(Jwt jwt) {
        var user=users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied"));
        if(!user.isActive() || !user.getRole().name().equals("ADMIN")) throw new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied");
    }
    private long count(String sql){return jdbc.queryForObject(sql,Long.class);}
    private int bounded(int value,int min,int max){if(value<min || value>max) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_PARAMETER","Invalid parameter"); return value;}
    private static final String CAPTURED=" currency='TRY' AND paid_at IS NOT NULL AND status IN ('SUCCEEDED','REFUND_PENDING','PARTIALLY_REFUNDED','REFUNDED') ";
    @GetMapping("/summary")
    public Map<String,Object> summary(@AuthenticationPrincipal Jwt jwt){
        authorize(jwt);
        Map<String,Object> r=new LinkedHashMap<>();
        r.put("totalCustomers",count("SELECT count(*) FROM users WHERE role='CUSTOMER'"));
        r.put("activeCustomers",count("SELECT count(*) FROM users WHERE role='CUSTOMER' AND active=true"));
        r.put("totalProducts",count("SELECT count(*) FROM products"));
        r.put("activeProducts",count("SELECT count(*) FROM products WHERE status='ACTIVE'"));
        r.put("totalOrders",count("SELECT count(*) FROM orders"));
        r.put("successfulPayments",count("SELECT count(*) FROM payments WHERE "+CAPTURED));
        BigDecimal gross=jdbc.queryForObject("SELECT coalesce(sum(amount),0) FROM payments WHERE "+CAPTURED,BigDecimal.class);
        BigDecimal refunds=jdbc.queryForObject("SELECT coalesce(sum(refunded_amount),0) FROM payments WHERE "+CAPTURED,BigDecimal.class);
        r.put("currency","TRY");r.put("grossCollected",gross);r.put("refundedAmount",refunds);r.put("netCollected",gross.subtract(refunds));
        r.put("paymentsRequiringReview",count("SELECT count(*) FROM payments WHERE status='REQUIRES_REVIEW'"));
        r.put("lowStockProducts",count("SELECT count(*) FROM products WHERE status='ACTIVE' AND has_variants=false AND stock_quantity<=5"));
        r.put("lowStockVariants",count("SELECT count(*) FROM product_variants v JOIN products p ON p.id=v.product_id WHERE p.status='ACTIVE' AND v.active=true AND v.stock_quantity<=5"));
        r.put("openSupportTickets",count("SELECT count(*) FROM support_tickets WHERE status NOT IN ('RESOLVED','CLOSED')"));
        return r;
    }
    @GetMapping("/orders")
    public Map<String,Long> orders(@AuthenticationPrincipal Jwt jwt){
        authorize(jwt); Map<String,Long> r=new LinkedHashMap<>();
        for(String s:List.of("PENDING_PAYMENT","CONFIRMED","PREPARING","READY_TO_SHIP","SHIPPED","DELIVERED","CANCELLED","EXPIRED")) r.put(s,0L);
        jdbc.query("SELECT status,count(*) FROM orders GROUP BY status",rs->{r.put(rs.getString(1),rs.getLong(2));});return r;
    }
    @GetMapping("/low-stock")
    public List<Map<String,Object>> lowStock(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="5") int threshold,@RequestParam(defaultValue="20") int limit){
        authorize(jwt);bounded(threshold,0,10000);bounded(limit,1,100);
        return jdbc.queryForList("SELECT * FROM (SELECT p.id AS product_id, CAST(NULL AS bigint) AS variant_id,p.name,p.sku,p.stock_quantity FROM products p WHERE p.status='ACTIVE' AND p.has_variants=false UNION ALL SELECT p.id,v.id,p.name,v.sku,v.stock_quantity FROM product_variants v JOIN products p ON p.id=v.product_id WHERE p.status='ACTIVE' AND v.active=true) s WHERE stock_quantity<=? ORDER BY stock_quantity,product_id,variant_id LIMIT ?",threshold,limit);
    }
    @GetMapping("/recent-orders")
    public List<Map<String,Object>> recentOrders(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="10") int limit){
        authorize(jwt);bounded(limit,1,100);
        return jdbc.queryForList("SELECT id,order_number,status,payment_status,total_price,currency,created_at FROM orders ORDER BY created_at DESC,id DESC LIMIT ?",limit);
    }
}
