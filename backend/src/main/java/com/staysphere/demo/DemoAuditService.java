package com.staysphere.demo;

import com.staysphere.entity.AuditLog;
import com.staysphere.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** No-op audit service for the demo profile. Logs to SLF4J only. */
@Service
@Profile("demo")
@Primary
public class DemoAuditService extends AuditService {

    private static final Logger log = LoggerFactory.getLogger(DemoAuditService.class);

    public DemoAuditService() {
        super(null, null, null);
    }

    @Override
    public void log(String action, String entityType, Object entityId, String details) {
        log.info("[DEMO-AUDIT] action={} entity={}/{} details={}", action, entityType, entityId, details);
    }

    @Override
    public Page<AuditLog> search(String search, String action, java.time.LocalDate from,
                                 java.time.LocalDate to, Pageable pageable) {
        return Page.empty(pageable);
    }
}
