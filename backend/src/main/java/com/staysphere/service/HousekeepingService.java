package com.staysphere.service;

import com.staysphere.dto.HousekeepingDtos;
import com.staysphere.dto.StaffDtos;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.MaintenanceRequest;
import com.staysphere.entity.Room;
import com.staysphere.entity.Staff;
import com.staysphere.enums.MaintenanceStatus;
import com.staysphere.enums.Priority;
import com.staysphere.enums.RoomStatus;
import com.staysphere.enums.TaskStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.HousekeepingMapper;
import com.staysphere.mapper.StaffMapper;
import com.staysphere.repository.HousekeepingTaskRepository;
import com.staysphere.repository.MaintenanceRequestRepository;
import com.staysphere.repository.RoomRepository;
import com.staysphere.repository.StaffRepository;
import com.staysphere.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class HousekeepingService {

    private final HousekeepingTaskRepository taskRepository;
    private final MaintenanceRequestRepository maintenanceRepository;
    private final RoomRepository roomRepository;
    private final StaffRepository staffRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    // ------------------------------------------------------------------ tasks

    @Transactional(readOnly = true)
    public Page<HousekeepingDtos.TaskResponse> search(TaskStatus status, Priority priority, Long roomId,
                                                      Long staffId, boolean mineOnly, Pageable pageable) {
        Long myStaffId = mineOnly ? currentStaffId() : staffId;
        Specification<HousekeepingTask> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (roomId != null) {
                predicates.add(cb.equal(root.get("room").get("id"), roomId));
            }
            if (myStaffId != null) {
                predicates.add(cb.equal(root.get("assignedStaff").get("id"), myStaffId));
            } else if (mineOnly) {
                predicates.add(cb.disjunction());
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return taskRepository.findAll(spec, pageable).map(HousekeepingMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public HousekeepingDtos.TaskResponse get(Long id) {
        return HousekeepingMapper.toResponse(requireTask(id));
    }

    @Transactional
    public HousekeepingDtos.TaskResponse create(HousekeepingDtos.TaskCreateRequest request) {
        Room room = requireRoom(request.roomId());
        if (taskRepository.countOpenForRoom(room.getId()) > 0) {
            throw new ConflictException("Room " + room.getRoomNumber()
                    + " already has an open housekeeping task");
        }
        Staff staff = request.staffId() == null ? null : requireStaff(request.staffId());
        HousekeepingTask task = HousekeepingTask.builder()
                .room(room)
                .assignedStaff(staff)
                .taskDescription(request.taskDescription().trim())
                .priority(request.priority() == null ? Priority.MEDIUM : request.priority())
                .status(staff == null ? TaskStatus.PENDING : TaskStatus.ASSIGNED)
                .assignedDate(LocalDate.now())
                .dueDate(request.dueDate())
                .notes(request.notes())
                .createdBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .build();
        taskRepository.save(task);

        if (room.getStatus() == RoomStatus.AVAILABLE) {
            room.setStatus(RoomStatus.CLEANING);
            roomRepository.save(room);
        }
        auditService.log("HOUSEKEEPING_TASK_CREATED", "HOUSEKEEPING_TASK", task.getId(),
                "Task for room " + room.getRoomNumber());
        return HousekeepingMapper.toResponse(task);
    }

    @Transactional
    public HousekeepingDtos.TaskResponse update(Long id, HousekeepingDtos.TaskUpdateRequest request) {
        HousekeepingTask task = requireTask(id);
        if (request.taskDescription() != null && !request.taskDescription().isBlank()) {
            task.setTaskDescription(request.taskDescription().trim());
        }
        if (request.priority() != null) {
            task.setPriority(request.priority());
        }
        if (request.dueDate() != null) {
            task.setDueDate(request.dueDate());
        }
        if (request.notes() != null) {
            task.setNotes(request.notes());
        }
        if (request.staffId() != null) {
            Staff staff = requireStaff(request.staffId());
            task.setAssignedStaff(staff);
            if (task.getStatus() == TaskStatus.PENDING) {
                task.setStatus(TaskStatus.ASSIGNED);
            }
        }
        if (request.status() != null) {
            transition(task, request.status());
        }
        taskRepository.save(task);
        auditService.log("HOUSEKEEPING_TASK_UPDATED", "HOUSEKEEPING_TASK", task.getId(),
                "Status " + task.getStatus());
        return HousekeepingMapper.toResponse(task);
    }

    @Transactional
    public HousekeepingDtos.TaskResponse start(Long id) {
        HousekeepingTask task = requireTask(id);
        if (task.getStatus() == TaskStatus.ASSIGNED || task.getStatus() == TaskStatus.PENDING) {
            task.setStatus(TaskStatus.IN_PROGRESS);
            taskRepository.save(task);
            auditService.log("HOUSEKEEPING_TASK_STARTED", "HOUSEKEEPING_TASK", task.getId(), null);
        } else if (task.getStatus() != TaskStatus.IN_PROGRESS) {
            throw new BusinessException("Only pending or assigned tasks can be started");
        }
        return HousekeepingMapper.toResponse(task);
    }

    /**
     * Completing the cleaning is the only path that can return a CLEANING room to
     * AVAILABLE; a room with another open task or an open maintenance request stays blocked.
     */
    @Transactional
    public HousekeepingDtos.TaskResponse complete(Long id, String notes) {
        HousekeepingTask task = requireTask(id);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            return HousekeepingMapper.toResponse(task);
        }
        if (task.getStatus() == TaskStatus.CANCELLED) {
            throw new BusinessException("A cancelled task cannot be completed");
        }
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletionDate(LocalDateTime.now());
        if (notes != null && !notes.isBlank()) {
            task.setNotes(notes);
        }
        if (task.getAssignedStaff() == null) {
            Staff me = currentStaffId() == null ? null : requireStaff(currentStaffId());
            task.setAssignedStaff(me);
        }
        taskRepository.save(task);

        Room room = task.getRoom();
        boolean otherOpenTasks = taskRepository.countOpenForRoom(room.getId()) > 0;
        boolean openMaintenance = !maintenanceRepository.findByRoomIdAndStatusIn(
                room.getId(), List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS)).isEmpty();
        if (room.getStatus() == RoomStatus.CLEANING && !otherOpenTasks && !openMaintenance) {
            room.setStatus(RoomStatus.AVAILABLE);
            roomRepository.save(room);
        }
        auditService.log("HOUSEKEEPING_TASK_COMPLETED", "HOUSEKEEPING_TASK", task.getId(),
                "Room " + room.getRoomNumber() + " cleaned");
        return HousekeepingMapper.toResponse(task);
    }

    private void transition(HousekeepingTask task, TaskStatus target) {
        TaskStatus current = task.getStatus();
        if (current == target) {
            return;
        }
        boolean allowed = switch (current) {
            case PENDING -> target == TaskStatus.ASSIGNED || target == TaskStatus.IN_PROGRESS
                    || target == TaskStatus.CANCELLED;
            case ASSIGNED -> target == TaskStatus.IN_PROGRESS || target == TaskStatus.CANCELLED;
            case IN_PROGRESS -> target == TaskStatus.COMPLETED || target == TaskStatus.CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new BusinessException("Cannot move task from " + current + " to " + target);
        }
        task.setStatus(target);
        if (target == TaskStatus.COMPLETED) {
            task.setCompletionDate(LocalDateTime.now());
        }
    }

    @Transactional(readOnly = true)
    public List<StaffDtos.StaffResponse> housekeepingStaff() {
        List<Staff> staff = staffRepository
                .findByDepartmentIgnoreCaseAndActiveTrueOrderByFirstNameAsc("Housekeeping");
        if (staff.isEmpty()) {
            staff = staffRepository.findByActiveTrueOrderByFirstNameAsc();
        }
        return staff.stream().map(StaffMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<HousekeepingDtos.TaskResponse> roomsAwaitingCleaning() {
        return taskRepository.findAll((root, cq, cb) -> cb.and(
                        root.get("status").in(TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS),
                        cb.equal(root.get("room").get("status"), RoomStatus.CLEANING)))
                .stream().map(HousekeepingMapper::toResponse).toList();
    }

    // ------------------------------------------------------------ maintenance

    @Transactional
    public HousekeepingDtos.MaintenanceResponse reportIssue(HousekeepingDtos.MaintenanceCreateRequest request) {
        Room room = requireRoom(request.roomId());
        MaintenanceRequest req = MaintenanceRequest.builder()
                .room(room)
                .issueDescription(request.issueDescription().trim())
                .priority(request.priority() == null ? Priority.MEDIUM : request.priority())
                .status(MaintenanceStatus.OPEN)
                .reportedBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .reportedAt(LocalDateTime.now())
                .build();
        maintenanceRepository.save(req);

        boolean takeOutOfService = request.takeRoomOutOfService() == null || request.takeRoomOutOfService();
        if (takeOutOfService) {
            room.setStatus(RoomStatus.MAINTENANCE);
            roomRepository.save(room);
        }
        auditService.log("MAINTENANCE_REPORTED", "MAINTENANCE_REQUEST", req.getId(),
                "Room " + room.getRoomNumber() + ": " + req.getIssueDescription());
        return HousekeepingMapper.toResponse(req);
    }

    @Transactional
    public HousekeepingDtos.MaintenanceResponse updateMaintenance(Long id,
                                                                 HousekeepingDtos.MaintenanceUpdateRequest request) {
        MaintenanceRequest req = requireMaintenance(id);
        if (request.status() != null) {
            req.setStatus(request.status());
            if (request.status() == MaintenanceStatus.RESOLVED) {
                req.setResolvedAt(LocalDateTime.now());
            }
        }
        if (request.resolutionNotes() != null) {
            req.setResolutionNotes(request.resolutionNotes());
        }
        maintenanceRepository.save(req);

        if (req.getStatus() == MaintenanceStatus.RESOLVED) {
            Room room = req.getRoom();
            boolean otherOpen = !maintenanceRepository.findByRoomIdAndStatusIn(
                    room.getId(), List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS)).isEmpty();
            if (!otherOpen && room.getStatus() == RoomStatus.MAINTENANCE) {
                // A repaired room is re-cleaned before it can be sold again.
                boolean hasOpenTask = taskRepository.countOpenForRoom(room.getId()) > 0;
                if (hasOpenTask) {
                    room.setStatus(RoomStatus.CLEANING);
                } else {
                    HousekeepingTask cleaning = HousekeepingTask.builder()
                            .room(room)
                            .taskDescription("Post-maintenance cleaning for room " + room.getRoomNumber())
                            .priority(Priority.HIGH)
                            .status(TaskStatus.PENDING)
                            .assignedDate(LocalDate.now())
                            .build();
                    taskRepository.save(cleaning);
                    room.setStatus(RoomStatus.CLEANING);
                }
                roomRepository.save(room);
            }
        }
        auditService.log("MAINTENANCE_UPDATED", "MAINTENANCE_REQUEST", req.getId(),
                "Status " + req.getStatus());
        return HousekeepingMapper.toResponse(req);
    }

    @Transactional(readOnly = true)
    public List<HousekeepingDtos.MaintenanceResponse> maintenanceRequests(MaintenanceStatus status) {
        List<MaintenanceRequest> list = status == null
                ? maintenanceRepository.findAll(
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "reportedAt"))
                : maintenanceRepository.findByStatusOrderByReportedAtDesc(status);
        return list.stream().map(HousekeepingMapper::toResponse).toList();
    }

    // --------------------------------------------------------------- helpers

    @Transactional
    public HousekeepingTask createAutoCleaningTask(Room room) {
        HousekeepingTask task = HousekeepingTask.builder()
                .room(room)
                .taskDescription("Checkout cleaning for room " + room.getRoomNumber())
                .priority(Priority.HIGH)
                .status(TaskStatus.PENDING)
                .assignedDate(LocalDate.now())
                .dueDate(LocalDate.now())
                .createdBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .notes("Generated automatically at guest check-out")
                .build();
        return taskRepository.save(task);
    }

    private Long currentStaffId() {
        Long userId = currentUser.idOrNull();
        if (userId == null) {
            return null;
        }
        return staffRepository.findByUserId(userId).map(Staff::getId).orElse(null);
    }

    public HousekeepingTask requireTask(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Housekeeping task not found: " + id));
    }

    private MaintenanceRequest requireMaintenance(Long id) {
        return maintenanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance request not found: " + id));
    }

    private Staff requireStaff(Long id) {
        return staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found: " + id));
    }

    private Room requireRoom(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
    }
}
