package babyshop.controller;
import babyshop.enums.*;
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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/support")
public class SupportStatisticsController {
 private final JdbcTemplate jdbc;
 private final UserRepository users;
 private Map<String,Long> grouped(String sql, String[] keys) {
  Map<String,Long> result=new LinkedHashMap<>();
  for(String key:keys) result.put(key,0L);
  jdbc.query(sql, rs -> { result.put(rs.getString(1),rs.getLong(2)); });
  return result;
 }
 private long count(String sql){return jdbc.queryForObject(sql,Long.class);}
 @GetMapping("/statistics")
 @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public Map<String,Object> statistics(@AuthenticationPrincipal Jwt jwt){
  var user=users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied"));
  if(!user.isActive() || !user.getRole().name().equals("ADMIN")) throw new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Access denied");
  Map<String,Object> result=new LinkedHashMap<>();
  result.put("totalTickets",count("SELECT count(*) FROM support_tickets"));
  result.put("unassignedTickets",count("SELECT count(*) FROM support_tickets WHERE assigned_admin_id IS NULL AND status NOT IN ('RESOLVED','CLOSED')"));
  result.put("totalMessages",count("SELECT count(*) FROM support_messages"));
  result.put("byStatus",grouped("SELECT status,count(*) FROM support_tickets GROUP BY status",Arrays.stream(SupportTicketStatus.values()).map(Enum::name).toArray(String[]::new)));
  result.put("byPriority",grouped("SELECT priority,count(*) FROM support_tickets GROUP BY priority",Arrays.stream(SupportTicketPriority.values()).map(Enum::name).toArray(String[]::new)));
  result.put("byCategory",grouped("SELECT category,count(*) FROM support_tickets GROUP BY category",Arrays.stream(SupportTicketCategory.values()).map(Enum::name).toArray(String[]::new)));
  result.put("totalContactMessages",count("SELECT count(*) FROM contact_messages"));
  result.put("contactByStatus",grouped("SELECT status,count(*) FROM contact_messages GROUP BY status",new String[]{"NEW","READ","RESOLVED"}));
  return result;
 }
}
