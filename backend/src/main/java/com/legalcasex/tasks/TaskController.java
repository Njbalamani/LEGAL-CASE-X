package com.legalcasex.tasks;

import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.TaskPriority;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.tasks.dto.TaskDtos.TaskDashboard;
import com.legalcasex.tasks.dto.TaskDtos.TaskRequest;
import com.legalcasex.tasks.dto.TaskDtos.TaskResponse;
import com.legalcasex.tasks.dto.TaskDtos.TaskStatusRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public PageResponse<TaskResponse> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) TaskStatus status,
                                           @RequestParam(required = false) TaskPriority priority,
                                           @RequestParam(required = false) Long caseId,
                                           @RequestParam(required = false) Long lawyerId,
                                           @RequestParam(defaultValue = "false") boolean overdue,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return taskService.list(keyword, status, priority, caseId, lawyerId, overdue, page, size);
    }

    @GetMapping("/dashboard")
    public TaskDashboard dashboard() {
        return taskService.dashboard();
    }

    @GetMapping("/{id}")
    public TaskResponse get(@PathVariable Long id) {
        return taskService.get(id);
    }

    @PostMapping
    public TaskResponse create(@Valid @RequestBody TaskRequest request) {
        return taskService.create(request);
    }

    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return taskService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(@PathVariable Long id, @Valid @RequestBody TaskStatusRequest request) {
        return taskService.updateStatus(id, request);
    }
}
