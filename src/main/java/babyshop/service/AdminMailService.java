package babyshop.service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import babyshop.dto.common.PageResponse;
import babyshop.dto.mail.AdminMailResponse;
import babyshop.entity.MailOutbox;
import babyshop.enums.MailOutboxStatus;
import babyshop.enums.UserRole;
import babyshop.exception.ApiException;
import babyshop.repository.MailOutboxRepository;
import babyshop.repository.UserRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminMailService {
    private final MailOutboxRepository repository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminMailResponse> list(Long adminId, MailOutboxStatus status, int page, int size) {
        requireAdmin(adminId);
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Gecersiz sayfalama");
        }
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var result = status == null ? repository.findAll(pageable) : repository.findByStatus(status, pageable);
        return PageResponse.from(result.map(this::map));
    }

    @Transactional(readOnly = true)
    public AdminMailResponse get(Long adminId, Long id) {
        requireAdmin(adminId);
        return map(repository.findById(id).orElseThrow(this::notFound));
    }

    @Transactional(readOnly = true)
    public Map<MailOutboxStatus, Long> statistics(Long adminId) {
        requireAdmin(adminId);
        Map<MailOutboxStatus, Long> result = new EnumMap<>(MailOutboxStatus.class);
        for (var status : MailOutboxStatus.values()) {
            result.put(status, repository.countByStatus(status));
        }
        return result;
    }

    @Transactional
    public AdminMailResponse retry(Long adminId, Long id) {
        requireAdmin(adminId);
        MailOutbox mail = repository.findByIdForUpdate(id).orElseThrow(this::notFound);
        if (mail.getStatus() != MailOutboxStatus.FAILED) {
            throw new ApiException(HttpStatus.CONFLICT, "MAIL_RETRY_NOT_ALLOWED", "Yalnizca basarisiz mailler yeniden baslatilabilir");
        }
        mail.setStatus(MailOutboxStatus.RETRY);
        mail.setAttemptCount(0);
        mail.setNextAttemptAt(Instant.now());
        mail.setProcessingStartedAt(null);
        mail.setProcessingToken(null);
        mail.setSentAt(null);
        mail.setLastError(null);
        return map(repository.saveAndFlush(mail));
    }

    private void requireAdmin(Long id) {
        var user = userRepository.findById(id).orElse(null);
        if (user == null || !user.isActive() || user.getRole() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "Yetkiniz bulunmuyor");
        }
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "MAIL_NOT_FOUND", "Mail bulunamadi");
    }

    private AdminMailResponse map(MailOutbox m) {
        return new AdminMailResponse(m.getId(), m.getRecipient(), m.getSubject(), m.getEventKey(), m.getStatus(), m.getAttemptCount(), m.getMaxAttempts(), m.getNextAttemptAt(), m.getSentAt(), m.getLastError(), m.getCreatedAt());
    }
}
