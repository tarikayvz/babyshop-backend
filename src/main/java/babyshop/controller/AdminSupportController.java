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
@RestController @RequiredArgsConstructor @RequestMapping("/api/admin/support/tickets")
public class AdminSupportController {
 private final SupportService service;
 private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}
 @GetMapping public Object list(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) SupportTicketStatus status,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.list(uid(jwt),true,status,page,size);}
 @GetMapping("/{id}") public Object detail(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.detail(uid(jwt),id,true);}
 @GetMapping("/{id}/messages") public Object messages(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.messages(uid(jwt),id,true,page,size);}
 @GetMapping("/{id}/history") public Object history(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.history(uid(jwt),id,true,page,size);}
 @PostMapping("/{id}/messages") @ResponseStatus(HttpStatus.CREATED) public Object reply(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody Message r){return service.reply(uid(jwt),id,true,r);}
 @PatchMapping("/{id}/status") public Object status(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody Status r){return service.status(uid(jwt),id,r);}
 @PatchMapping("/{id}/priority") public Object priority(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody Priority r){return service.priority(uid(jwt),id,r);}
 @PatchMapping("/{id}/assign") public Object assign(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id,@Valid @RequestBody Assign r){return service.assign(uid(jwt),id,r);}
}
