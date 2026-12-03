package com.staysphere.repository;

import com.staysphere.entity.MaintenanceRequest;
import com.staysphere.enums.MaintenanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface MaintenanceRequestRepository
        extends JpaRepository<MaintenanceRequest, Long>, JpaSpecificationExecutor<MaintenanceRequest> {

    long countByStatusIn(List<MaintenanceStatus> statuses);

    List<MaintenanceRequest> findByStatusOrderByReportedAtDesc(MaintenanceStatus status);

    List<MaintenanceRequest> findByStatusInOrderByReportedAtDesc(List<MaintenanceStatus> statuses);

    List<MaintenanceRequest> findByRoomIdAndStatusIn(Long roomId, List<MaintenanceStatus> statuses);
}
