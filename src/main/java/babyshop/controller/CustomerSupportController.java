package babyshop.controller;
import babyshop.service.SupportService;
import babyshop.dto.support.SupportRequests.*;
import babyshop.enums.SupportTicketStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequiredArgsConstructor @RequestMapping("/api/customer/support/tickets")
public class CustomerSupportController {
 private final SupportService service;
 private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}
 @GetMapping public Object list(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) SupportTicketStatus status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(uid(jwt),false,status,page,size);}
 @GetMapping("/{id}") public Object detail(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.detail(uid(jwt),id,false);}
 @GetMapping("/{id}/messages") public Object messages(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.messages(uid(jwt),id,false,page,size);}
 @GetMapping("/{id}/history") public Object history(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.history(uid(jwt),id,false,page,size);}
 @PostMapping("/{id}/messages") @ResponseStatus(HttpStatus.CREATED) public Object reply(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody Message r){return service.reply(uid(jwt),id,false,r);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Object create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Create r){return service.create(uid(jwt),r);}
 @PatchMapping("/{id}/close") public Object close(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.close(uid(jwt),id);}
}
