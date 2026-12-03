package com.staysphere.demo;

import com.staysphere.dto.HousekeepingDtos;
import com.staysphere.dto.StaffDtos;
import com.staysphere.enums.MaintenanceStatus;
import com.staysphere.enums.Priority;
import com.staysphere.enums.TaskStatus;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.HousekeepingService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoHousekeepingService extends HousekeepingService {

    public DemoHousekeepingService() {
        super(null, null, null, null, null, null);
    }

    @Override
    public Page<HousekeepingDtos.TaskResponse> search(TaskStatus status, Priority priority, Long roomId,
                                                      Long staffId, boolean mineOnly, Pageable pageable) {
        LocalDate today = LocalDate.now();
        List<HousekeepingDtos.TaskResponse> filtered = DemoDataStore.tasks(today).stream()
                .filter(t -> status == null || t.status() == status)
                .filter(t -> priority == null || t.priority() == priority)
                .filter(t -> roomId == null || t.roomId().equals(roomId))
                .filter(t -> staffId == null || staffId.equals(t.staffId()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<HousekeepingDtos.TaskResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public HousekeepingDtos.TaskResponse get(Long id) {
        LocalDate today = LocalDate.now();
        return DemoDataStore.tasks(today).stream().filter(t -> t.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Task not found: " + id));
    }

    @Override
    public HousekeepingDtos.TaskResponse create(HousekeepingDtos.TaskCreateRequest request) {
        throw new com.staysphere.exception.BusinessException("Task creation is not available in demo mode");
    }

    @Override
    public HousekeepingDtos.TaskResponse update(Long id, HousekeepingDtos.TaskUpdateRequest request) {
        throw new com.staysphere.exception.BusinessException("Task update is not available in demo mode");
    }

    @Override
    public HousekeepingDtos.TaskResponse start(Long id) {
        throw new com.staysphere.exception.BusinessException("Task start is not available in demo mode");
    }

    @Override
    public HousekeepingDtos.TaskResponse complete(Long id, String notes) {
        throw new com.staysphere.exception.BusinessException("Task completion is not available in demo mode");
    }

    @Override
    public List<StaffDtos.StaffResponse> housekeepingStaff() {
        return DemoDataStore.STAFF.stream()
                .filter(s -> "Housekeeping".equalsIgnoreCase(s.department())).toList();
    }

    @Override
    public List<HousekeepingDtos.TaskResponse> roomsAwaitingCleaning() {
        LocalDate today = LocalDate.now();
        return DemoDataStore.tasks(today).stream()
                .filter(t -> t.status() == TaskStatus.PENDING || t.status() == TaskStatus.ASSIGNED
                        || t.status() == TaskStatus.IN_PROGRESS)
                .toList();
    }

    @Override
    public List<HousekeepingDtos.MaintenanceResponse> maintenanceRequests(MaintenanceStatus status) {
        return DemoDataStore.maintenanceRequests().stream()
                .filter(m -> status == null || m.status() == status).toList();
    }

    @Override
    public HousekeepingDtos.MaintenanceResponse reportIssue(HousekeepingDtos.MaintenanceCreateRequest request) {
        throw new com.staysphere.exception.BusinessException("Maintenance reporting is not available in demo mode");
    }

    @Override
    public HousekeepingDtos.MaintenanceResponse updateMaintenance(Long id,
                                                                  HousekeepingDtos.MaintenanceUpdateRequest request) {
        throw new com.staysphere.exception.BusinessException("Maintenance update is not available in demo mode");
    }
}
