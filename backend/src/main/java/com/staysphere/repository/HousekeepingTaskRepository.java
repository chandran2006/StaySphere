package com.staysphere.repository;

import com.staysphere.entity.HousekeepingTask;
import com.staysphere.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long>, JpaSpecificationExecutor<HousekeepingTask> {

    List<HousekeepingTask> findByRoomIdAndStatusIn(Long roomId, List<TaskStatus> statuses);

    Optional<HousekeepingTask> findFirstByRoomIdAndStatusInOrderByCreatedAtDesc(Long roomId, List<TaskStatus> statuses);

    long countByStatus(TaskStatus status);

    List<HousekeepingTask> findByAssignedDateBetweenOrderByAssignedDateAsc(java.time.LocalDate from, java.time.LocalDate to);

    long countByAssignedStaffIdAndStatus(Long staffId, TaskStatus status);

    @Query("select t.status, count(t) from HousekeepingTask t group by t.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
            select t.assignedStaff.id, count(t),
                   sum(case when t.status = com.staysphere.enums.TaskStatus.COMPLETED then 1 else 0 end)
            from HousekeepingTask t
            where t.assignedStaff is not null
            group by t.assignedStaff.id
            """)
    List<Object[]> staffCompletionStats();

    @Query("""
            select count(t) from HousekeepingTask t
            where t.room.id = :roomId
              and t.status in (com.staysphere.enums.TaskStatus.PENDING,
                               com.staysphere.enums.TaskStatus.ASSIGNED,
                               com.staysphere.enums.TaskStatus.IN_PROGRESS)
            """)
    long countOpenForRoom(@Param("roomId") Long roomId);
}
