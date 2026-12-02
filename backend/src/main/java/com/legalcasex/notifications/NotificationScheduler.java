package com.legalcasex.notifications;

import com.legalcasex.billing.InvoiceService;
import com.legalcasex.common.enums.Enums.NotificationType;
import com.legalcasex.common.enums.Enums.TaskStatus;
import com.legalcasex.hearings.HearingService;
import com.legalcasex.hearings.entity.Hearing;
import com.legalcasex.tasks.entity.Task;
import com.legalcasex.tasks.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumSet;

@Component
@ConditionalOnProperty(name = "legalcasex.reminders.enabled", havingValue = "true", matchIfMissing = true)
public class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);
    private static final EnumSet<TaskStatus> CLOSED =
            EnumSet.of(TaskStatus.DONE, TaskStatus.CANCELLED);

    private final HearingService hearingService;
    private final TaskRepository taskRepository;
    private final InvoiceService invoiceService;
    private final NotificationService notificationService;

    public NotificationScheduler(HearingService hearingService,
                                 TaskRepository taskRepository,
                                 InvoiceService invoiceService,
                                 NotificationService notificationService) {
        this.hearingService = hearingService;
        this.taskRepository = taskRepository;
        this.invoiceService = invoiceService;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "${legalcasex.reminders.cron:0 0 8,20 * * *}")
    @Transactional
    public void dispatchReminders() {
        int hearings = remindHearings();
        int tasks = remindOverdueTasks();
        int overdueInvoices = invoiceService.markOverdue();
        log.info("Reminder run complete: {} hearing reminders, {} task alerts, {} invoices marked overdue",
                hearings, tasks, overdueInvoices);
    }

    private int remindHearings() {
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (Hearing hearing : hearingService.dueReminders(now, now.plusHours(24))) {
            String message = "Hearing for " + hearing.getLegalCase().getCaseNumber() + " - "
                    + hearing.getLegalCase().getTitle() + " on " + hearing.getHearingDate()
                    + " (" + hearing.getPurpose() + ")";
            if (hearing.getLegalCase().getLeadLawyer() != null) {
                notificationService.notifyUser(hearing.getLegalCase().getLeadLawyer().getUser().getId(),
                        "Upcoming hearing", message, NotificationType.HEARING_REMINDER, "/hearings");
            }
            if (hearing.getLegalCase().getClient().getUser() != null) {
                notificationService.notifyUser(hearing.getLegalCase().getClient().getUser().getId(),
                        "Upcoming hearing", message, NotificationType.HEARING_REMINDER, "/hearings");
            }
            hearingService.markReminderSent(hearing);
            count++;
        }
        return count;
    }

    private int remindOverdueTasks() {
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (Task task : taskRepository.findByDueDateBeforeAndStatusNotInAndAlertSentFalse(now, CLOSED)) {
            notificationService.notifyUser(task.getAssignedTo().getUser().getId(),
                    "Overdue task", "Task \"" + task.getTitle() + "\" was due on " + task.getDueDate(),
                    NotificationType.DEADLINE_ALERT, "/tasks");
            task.setAlertSent(true);
            taskRepository.save(task);
            count++;
        }
        return count;
    }
}
