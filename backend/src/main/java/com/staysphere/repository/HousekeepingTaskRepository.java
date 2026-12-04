package com.staysphere.repository;

import com.staysphere.entity.HousekeepingTask;
import com.staysphere.enums.TaskStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HousekeepingTaskRepository extends MongoRepository<HousekeepingTask, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations, DocumentLockOperations {

    @Query("{ 'room.$id': ?0, 'status': { $in: ?1 } }")
    List<HousekeepingTask> findByRoomIdAndStatusIn(Long roomId, List<TaskStatus> statuses);

    @Query(value = "{ 'room.$id': ?0, 'status': { $in: ?1 } }", sort = "{ 'createdAt': -1 }")
    Optional<HousekeepingTask> findFirstByRoomIdAndStatusInOrderByCreatedAtDesc(
            Long roomId, List<TaskStatus> statuses);

    long countByStatus(TaskStatus status);

    List<HousekeepingTask> findByAssignedDateBetweenOrderByAssignedDateAsc(LocalDate from, LocalDate to);

    @Query(value = "{ 'assignedStaff.$id': ?0, 'status': ?1 }", count = true)
    long countByAssignedStaffIdAndStatus(Long staffId, TaskStatus status);
}
