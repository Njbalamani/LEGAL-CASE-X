package com.legalcasex.notifications;

import com.legalcasex.audit.AuditService;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.NotificationChannel;
import com.legalcasex.common.enums.Enums.NotificationType;
import com.legalcasex.notifications.dto.NotificationDtos.NotificationResponse;
import com.legalcasex.notifications.entity.Notification;
import com.legalcasex.notifications.repository.NotificationRepository;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AuditService auditService;
    private final boolean mailEnabled;
    private final String mailFrom;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               SimpMessagingTemplate messagingTemplate,
                               ObjectProvider<JavaMailSender> mailSenderProvider,
                               AuditService auditService,
                               @Value("${legalcasex.mail.enabled}") boolean mailEnabled,
                               @Value("${legalcasex.mail.from}") String mailFrom) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.messagingTemplate = messagingTemplate;
        this.mailSenderProvider = mailSenderProvider;
        this.auditService = auditService;
        this.mailEnabled = mailEnabled;
        this.mailFrom = mailFrom;
    }

    @Transactional
    public NotificationResponse notifyUser(Long userId, String title, String message,
                                           NotificationType type, String link) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || !user.isEnabled()) {
            return null;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setType(type);
        notification.setChannel(mailEnabled ? NotificationChannel.BOTH : NotificationChannel.IN_APP);
        notification.setLink(link);
        notification.setRead(false);
        notificationRepository.save(notification);
        NotificationResponse response = NotificationResponse.from(notification);
        try {
            messagingTemplate.convertAndSend("/topic/notifications/" + userId, response);
        } catch (Exception ex) {
            log.warn("Unable to publish websocket notification: {}", ex.getMessage());
        }
        if (mailEnabled) {
            sendEmail(user.getEmail(), title, message);
        }
        return response;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> mine(int page, int size) {
        var result = notificationRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.currentUserId(),
                PageRequest.of(page, Math.min(Math.max(size, 1), 100)));
        return PageResponse.from(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByUserIdAndReadFalse(SecurityUtils.currentUserId());
    }

    @Transactional
    public void markRead(Long id) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!notification.getUser().getId().equals(SecurityUtils.currentUserId())) {
            throw ApiException.forbidden("You can only update your own notifications");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public int markAllRead() {
        return notificationRepository.markAllRead(SecurityUtils.currentUserId());
    }

    public void auditBroadcast(String action, String details) {
        auditService.record(action, "Notification", null, details);
    }

    private void sendEmail(String to, String subject, String body) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
        } catch (Exception ex) {
            log.warn("Unable to send email notification to {}: {}", to, ex.getMessage());
        }
    }
}
