package babyshop.controller;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import babyshop.dto.common.PageResponse;
import babyshop.dto.mail.AdminMailResponse;
import babyshop.enums.MailOutboxStatus;
import babyshop.service.AdminMailService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/mails")
@RequiredArgsConstructor
public class AdminMailController {
    private final AdminMailService service;

    @GetMapping
    public PageResponse<AdminMailResponse> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) MailOutboxStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(id(jwt), status, page, size);
    }
    @GetMapping("/statistics")
    public Map<MailOutboxStatus, Long> statistics(@AuthenticationPrincipal Jwt jwt) {
        return service.statistics(id(jwt));
    }
    @GetMapping("/{id}")
    public AdminMailResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.get(id(jwt), id);
    }
    @PostMapping("/{id}/retry")
    public AdminMailResponse retry(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return service.retry(id(jwt), id);
    }
    private Long id(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }
}
