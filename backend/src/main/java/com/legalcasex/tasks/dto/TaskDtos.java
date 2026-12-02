package com.legalcasex.tasks.dto;

import com.legalcasex.common.enums.Enums.TaskPriority;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.tasks.entity.Task;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class TaskDtos {

    private TaskDtos() {
    }

    public record TaskRequest(
            @NotBlank @Size(max = 220) String title,
            @Size(max = 3000) String description,
            Long caseId,
            @NotNull Long assignedLawyerId,
            @NotNull LocalDateTime dueDate,
            @NotNull TaskPriority priority,
            TaskStatus status
    ) {
    }

    public record TaskResponse(
            Long id, String title, String description, Long caseId, String caseNumber,
            Long assignedLawyerId, String assignedLawyerName, LocalDateTime dueDate,
            TaskStatus status, TaskPriority priority, Instant completedAt, boolean overdue,
            String createdByName, Instant createdAt
    ) {
        public static TaskResponse from(Task t) {
            boolean overdue = t.getDueDate().isBefore(LocalDateTime.now())
                    && t.getStatus() != TaskStatus.DONE && t.getStatus() != TaskStatus.CANCELLED;
            return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(),
                    t.getLegalCase() == null ? null : t.getLegalCase().getId(),
                    t.getLegalCase() == null ? null : t.getLegalCase().getCaseNumber(),
                    t.getAssignedTo().getId(), t.getAssignedTo().getUser().getFullName(),
                    t.getDueDate(), t.getStatus(), t.getPriority(), t.getCompletedAt(), overdue,
                    t.getCreatedBy() == null ? null : t.getCreatedBy().getFullName(), t.getCreatedAt());
        }
    }

    public record TaskStatusRequest(@NotNull TaskStatus status) {
    }

    public record TaskDashboard(
            long openTasks, long overdueTasks, long dueToday, long completedToday,
            List<TaskResponse> today, List<TaskResponse> overdue, List<TaskResponse> upcoming
    ) {
    }
}
