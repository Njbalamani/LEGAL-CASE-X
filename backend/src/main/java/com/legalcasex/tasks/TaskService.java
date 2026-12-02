package com.legalcasex.tasks;

import com.legalcasex.audit.AuditService;
import com.legalcasex.cases.CaseService;
import com.legalcasex.cases.entity.LegalCase;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.TaskPriority;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.lawyers.entity.Lawyer;
import com.legalcasex.lawyers.repository.LawyerRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.tasks.dto.TaskDtos.TaskDashboard;
import com.legalcasex.tasks.dto.TaskDtos.TaskRequest;
import com.legalcasex.tasks.dto.TaskDtos.TaskResponse;
import com.legalcasex.tasks.dto.TaskDtos.TaskStatusRequest;
import com.legalcasex.tasks.entity.Task;
import com.legalcasex.tasks.repository.TaskRepository;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

@Service
public class TaskService {

    private static final EnumSet<TaskStatus> CLOSED_STATUSES = EnumSet.of(TaskStatus.DONE, TaskStatus.CANCELLED);

    private final TaskRepository taskRepository;
    private final LawyerRepository lawyerRepository;
    private final UserRepository userRepository;
    private final CaseService caseService;
    private final AuditService auditService;
    private final com.legalcasex.notifications.NotificationService notificationService;

    public TaskService(TaskRepository taskRepository,
                       LawyerRepository lawyerRepository,
                       UserRepository userRepository,
                       CaseService caseService,
                       AuditService auditService,
                       com.legalcasex.notifications.NotificationService notificationService) {
        this.taskRepository = taskRepository;
        this.lawyerRepository = lawyerRepository;
        this.userRepository = userRepository;
        this.caseService = caseService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> list(String keyword, TaskStatus status, TaskPriority priority,
                                           Long caseId, Long lawyerId, boolean overdue, int page, int size) {
        requireStaff();
        Long effectiveLawyerId = lawyerId;
        if (SecurityUtils.hasAnyRole(com.legalcasex.common.enums.Enums.Role.ADVOCATE)
                && effectiveLawyerId == null) {
            effectiveLawyerId = SecurityUtils.lawyerIdOrNull();
        }
        var pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.ASC, "dueDate"));
        var result = taskRepository.search(blankToNull(keyword), status, priority, caseId, effectiveLawyerId,
                overdue, LocalDateTime.now(), CLOSED_STATUSES, pageable);
        return PageResponse.from(result, TaskResponse::from);
    }

    @Transactional(readOnly = true)
    public TaskResponse get(Long id) {
        requireStaff();
        return TaskResponse.from(require(id));
    }

    @Transactional
    public TaskResponse create(TaskRequest request) {
        requireStaff();
        Task task = new Task();
        apply(task, request);
        task.setCreatedBy(currentUser());
        task.setStatus(request.status() == null ? TaskStatus.TODO : request.status());
        taskRepository.save(task);
        if (task.getLegalCase() != null) {
            caseService.addTimeline(task.getLegalCase(), "TASK_CREATED",
                    "Task created: " + task.getTitle());
        }
        auditService.record("TASK_CREATED", "Task", task.getId(), "Created task " + task.getTitle());
        notificationService.notifyUser(task.getAssignedTo().getUser().getId(), "New task assigned",
                task.getTitle() + " is due " + task.getDueDate(),
                com.legalcasex.common.enums.Enums.NotificationType.TASK_ASSIGNED, "/tasks");
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse update(Long id, TaskRequest request) {
        requireStaff();
        Task task = require(id);
        apply(task, request);
        if (request.status() != null) {
            setStatus(task, request.status());
        }
        taskRepository.save(task);
        auditService.record("TASK_UPDATED", "Task", task.getId(), "Updated task " + task.getTitle());
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse updateStatus(Long id, TaskStatusRequest request) {
        requireStaff();
        Task task = require(id);
        setStatus(task, request.status());
        taskRepository.save(task);
        if (task.getLegalCase() != null && request.status() == TaskStatus.DONE) {
            caseService.addTimeline(task.getLegalCase(), "TASK_COMPLETED",
                    "Task completed: " + task.getTitle());
        }
        auditService.record("TASK_STATUS_CHANGED", "Task", task.getId(),
                "Status " + request.status());
        return TaskResponse.from(task);
    }

    @Transactional(readOnly = true)
    public TaskDashboard dashboard() {
        requireStaff();
        Long lawyerId = SecurityUtils.lawyerIdOrNull();
        List<Task> tasks = taskRepository.openTasks(lawyerId, CLOSED_STATUSES);
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);
        LocalDateTime weekAhead = startOfDay.plusDays(8);
        List<TaskResponse> dueToday = tasks.stream()
                .filter(t -> !t.getDueDate().isBefore(startOfDay) && !t.getDueDate().isAfter(endOfDay))
                .map(TaskResponse::from).toList();
        List<TaskResponse> overdue = tasks.stream()
                .filter(t -> t.getDueDate().isBefore(startOfDay))
                .map(TaskResponse::from).toList();
        List<TaskResponse> upcoming = tasks.stream()
                .filter(t -> t.getDueDate().isAfter(endOfDay) && t.getDueDate().isBefore(weekAhead))
                .map(TaskResponse::from).toList();
        long completedToday = taskRepository.countCompletedBetween(TaskStatus.DONE,
                startOfDay.toInstant(java.time.ZoneOffset.UTC), endOfDay.toInstant(java.time.ZoneOffset.UTC),
                lawyerId);
        return new TaskDashboard(tasks.size(), overdue.size(), dueToday.size(), completedToday,
                dueToday, overdue, upcoming);
    }

    private void apply(Task task, TaskRequest request) {
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setPriority(request.priority());
        LegalCase legalCase = request.caseId() == null ? null : caseService.requireAccessible(request.caseId());
        task.setLegalCase(legalCase);
        Lawyer lawyer = lawyerRepository.findById(request.assignedLawyerId())
                .orElseThrow(() -> ApiException.notFound("Assigned lawyer not found"));
        task.setAssignedTo(lawyer);
    }

    private void setStatus(Task task, TaskStatus status) {
        task.setStatus(status);
        if (status == TaskStatus.DONE) {
            task.setCompletedAt(Instant.now());
        } else {
            task.setCompletedAt(null);
        }
    }

    private Task require(Long id) {
        return taskRepository.findById(id).orElseThrow(() -> ApiException.notFound("Task not found"));
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }

    private void requireStaff() {
        if (SecurityUtils.isClient()) {
            throw ApiException.forbidden("Tasks are restricted to firm staff");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
