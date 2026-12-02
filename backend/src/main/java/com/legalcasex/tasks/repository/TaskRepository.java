package com.legalcasex.tasks.repository;

import com.legalcasex.common.enums.Enums.TaskPriority;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.tasks.entity.Task;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("""
            select t from Task t
            where (:keyword is null or lower(t.title) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(t.legalCase.caseNumber, '')) like lower(concat('%', :keyword, '%')))
              and (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (:caseId is null or t.legalCase.id = :caseId)
              and (:lawyerId is null or t.assignedTo.id = :lawyerId)
              and (:overdue = false or (t.dueDate < :now and t.status not in :closedStatuses))
            """)
    Page<Task> search(@Param("keyword") String keyword,
                      @Param("status") TaskStatus status,
                      @Param("priority") TaskPriority priority,
                      @Param("caseId") Long caseId,
                      @Param("lawyerId") Long lawyerId,
                      @Param("overdue") boolean overdue,
                      @Param("now") LocalDateTime now,
                      @Param("closedStatuses") Collection<TaskStatus> closedStatuses,
                      Pageable pageable);

    @Query("""
            select t from Task t
            where (:lawyerId is null or t.assignedTo.id = :lawyerId)
              and t.status not in :closedStatuses
            order by t.dueDate asc
            """)
    List<Task> openTasks(@Param("lawyerId") Long lawyerId,
                         @Param("closedStatuses") Collection<TaskStatus> closedStatuses);

    @Query("""
            select count(t) from Task t
            where t.status = :doneStatus
              and t.completedAt between :from and :to
              and (:lawyerId is null or t.assignedTo.id = :lawyerId)
            """)
    long countCompletedBetween(@Param("doneStatus") TaskStatus doneStatus,
                               @Param("from") Instant from,
                               @Param("to") Instant to,
                               @Param("lawyerId") Long lawyerId);

    List<Task> findByDueDateBeforeAndStatusNotInAndAlertSentFalse(LocalDateTime dateTime,
                                                                  Collection<TaskStatus> closedStatuses);

    long countByStatus(TaskStatus status);

    long countByStatusIn(Collection<TaskStatus> statuses);

    long countByDueDateBeforeAndStatusNotIn(LocalDateTime now, Collection<TaskStatus> closedStatuses);
}
