package com.staysphere.repository;

import com.staysphere.entity.AuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuditLogRepository extends MongoRepository<AuditLog, Long>,
        DocumentSearchOperations {
}
