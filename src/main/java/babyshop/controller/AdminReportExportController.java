package babyshop.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import babyshop.exception.ApiException;
import java.time.LocalDate;
import java.util.*;
import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/reports")
public class AdminReportExportController {
    private final AdminReportsController reports;

    @GetMapping("/{report}/csv")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal Jwt jwt,
        @PathVariable String report,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue="20") int limit) {
        Map<String,Object> data;
        List<String> columns;
        switch(report) {
            case "sales" -> { data=reports.sales(jwt,from,to); columns=List.of("day","order_count","paid_order_count","cancelled_or_expired_count"); }
            case "revenue" -> { data=reports.revenue(jwt,from,to); columns=List.of("day","gross_collected","refunded_amount","net_collected"); }
            case "products" -> { data=reports.products(jwt,from,to,limit); columns=List.of("product_id","variant_id","name","sku","sold_quantity","gross_line_total"); }
            case "customers" -> { data=reports.customers(jwt,from,to,limit); columns=List.of("user_id","paid_order_count","gross_collected","lifetime_refunds_for_payments","net_for_payments"); }
            case "breakdown" -> { data=reports.breakdown(jwt,from,to); columns=List.of("item_type","sold_quantity","gross_line_total"); }
            case "charges" -> { data=reports.charges(jwt,from,to); columns=List.of("paid_orders","order_total","shipping_fee","discount_amount","packaging_fee"); }
            default -> throw new ApiException(HttpStatus.NOT_FOUND,"REPORT_NOT_FOUND","Report not found");
        }
        StringBuilder csv=new StringBuilder("\uFEFF");
        csv.append(String.join(";",columns)).append("\r\n");
        for(Object item:(List<?>)data.get("rows")) {
            Map<?,?> row=(Map<?,?>)item;
            StringJoiner line=new StringJoiner(";");
            for(String column:columns) line.add(cell(row.get(column)));
            csv.append(line).append("\r\n");
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+report+"-"+data.get("from")+"-"+data.get("to")+".csv\"")
            .header(HttpHeaders.CACHE_CONTROL,"no-store")
            .header("X-Content-Type-Options","nosniff")
            .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
    private String cell(Object value) {
        if(value==null) return "";
        String text=value.toString();
        if(value instanceof Number) return text.replace('.',',');
        String trimmed=text.stripLeading();
        if(!trimmed.isEmpty() && "=+-@＝＋－＠".indexOf(trimmed.charAt(0))>=0 || text.startsWith("\t") || text.startsWith("\r") || text.startsWith("\n")) text="'"+text;
        return "\""+text.replace("\"","\"\"")+"\"";
    }
}
