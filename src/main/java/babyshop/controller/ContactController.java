package babyshop.controller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
import babyshop.exception.ApiException;
import java.util.*;
@RestController @RequiredArgsConstructor
public class ContactController {
 private final JdbcTemplate jdbc;
 public record Contact(@NotBlank @Size(max=120) String name,@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=150) String subject,@NotBlank @Size(max=5000) String message){}
 public record Status(@NotNull @Pattern(regexp="READ|RESOLVED") String status){}
 @PostMapping("/api/contact") @ResponseStatus(HttpStatus.CREATED)
 public Map<String,String> create(@Valid @RequestBody Contact r){jdbc.update("INSERT INTO contact_messages(name,email,subject,message) VALUES (?,?,?,?)",r.name().trim(),r.email().trim(),r.subject().trim(),r.message().trim());return Map.of("message","Mesajiniz alindi");}
 @GetMapping("/api/admin/contact/messages")
 public List<Map<String,Object>> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){if(page<0||size<1||size>100)throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_PAGE","Invalid page");return jdbc.queryForList("SELECT * FROM contact_messages ORDER BY id DESC LIMIT ? OFFSET ?",size,(long)page*size);}
 @PatchMapping("/api/admin/contact/messages/{id}/status")
 public Map<String,String> status(@PathVariable Long id,@Valid @RequestBody Status r){if(jdbc.update("UPDATE contact_messages SET status=? WHERE id=?",r.status(),id)==0)throw new ApiException(HttpStatus.NOT_FOUND,"CONTACT_NOT_FOUND","Contact not found");return Map.of("status",r.status());}
}
