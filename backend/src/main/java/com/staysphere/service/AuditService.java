package com.staysphere.service;

import com.staysphere.entity.AuditLog;
import com.staysphere.entity.User;
import com.staysphere.repository.AuditLogRepository;
import com.staysphere.repository.UserRepository;
import com.staysphere.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    /** Records an audit entry for the current request. Failures never break the business operation. */
    @Transactional
    public void log(String action, String entityType, Object entityId, String details) {
        try {
            String username = currentUser.username();
            Long userId = userRepository.findByUsername(username).map(User::getId).orElse(null);
            auditLogRepository.save(AuditLog.builder()
                    .userId(userId)
                    .username(username)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId == null ? null : String.valueOf(entityId))
                    .details(details)
                    .ipAddress(clientIp())
                    .createdAt(LocalDateTime.now())
                    .build());
        } catch (RuntimeException ignored) {
            // Auditing must never fail the caller.
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(String search, String action, LocalDate from, LocalDate to,
                                 Pageable pageable) {
        return auditLogRepository.searchAuditLogs(search, action, from, to, pageable);
    }

    private String clientIp() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
