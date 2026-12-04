package com.staysphere.repository;

import com.staysphere.entity.MaintenanceRequest;
import com.staysphere.enums.MaintenanceStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface MaintenanceRequestRepository extends MongoRepository<MaintenanceRequest, Long> {

    long countByStatusIn(List<MaintenanceStatus> statuses);

    List<MaintenanceRequest> findByStatusOrderByReportedAtDesc(MaintenanceStatus status);

    List<MaintenanceRequest> findByStatusInOrderByReportedAtDesc(List<MaintenanceStatus> statuses);

    @Query("{ 'room.$id': ?0, 'status': { $in: ?1 } }")
    List<MaintenanceRequest> findByRoomIdAndStatusIn(Long roomId, List<MaintenanceStatus> statuses);
}
