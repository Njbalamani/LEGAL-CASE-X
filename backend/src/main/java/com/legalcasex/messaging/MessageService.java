package com.legalcasex.messaging;

import com.legalcasex.audit.AuditService;
import com.legalcasex.common.ApiException;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.NotificationType;
import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.messaging.dto.MessageDtos.ContactResponse;
import com.legalcasex.messaging.dto.MessageDtos.MessageResponse;
import com.legalcasex.messaging.dto.MessageDtos.SendMessageRequest;
import com.legalcasex.messaging.entity.Message;
import com.legalcasex.messaging.repository.MessageRepository;
import com.legalcasex.notifications.NotificationService;
import com.legalcasex.security.SecurityUtils;
import com.legalcasex.users.entity.User;
import com.legalcasex.users.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public MessageService(MessageRepository messageRepository,
                          UserRepository userRepository,
                          NotificationService notificationService,
                          AuditService auditService) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> contacts() {
        Long selfId = SecurityUtils.currentUserId();
        boolean client = SecurityUtils.isClient();
        return userRepository.findByEnabledTrueOrderByFullNameAsc().stream()
                .filter(u -> !u.getId().equals(selfId))
                .filter(u -> !client || u.getRole() != Role.CLIENT)
                .map(ContactResponse::from)
                .toList();
    }

    @Transactional
    public MessageResponse send(SendMessageRequest request) {
        if (request.recipientId().equals(SecurityUtils.currentUserId())) {
            throw ApiException.badRequest("You cannot send a message to yourself");
        }
        User sender = currentUser();
        User recipient = userRepository.findById(request.recipientId())
                .filter(User::isEnabled)
                .orElseThrow(() -> ApiException.notFound("Recipient not found"));
        Message message = new Message();
        message.setSender(sender);
        message.setRecipient(recipient);
        message.setSubject(request.subject());
        message.setBody(request.body());
        message.setSentAt(Instant.now());
        message.setRead(false);
        messageRepository.save(message);
        notificationService.notifyUser(recipient.getId(), "New message from " + sender.getFullName(),
                request.subject(), NotificationType.MESSAGE, "/messages");
        auditService.record("MESSAGE_SENT", "Message", message.getId(),
                "Message to " + recipient.getEmail());
        return MessageResponse.from(message);
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> inbox(int page, int size) {
        var result = messageRepository.findByRecipientIdOrderBySentAtDesc(SecurityUtils.currentUserId(),
                PageRequest.of(page, Math.min(Math.max(size, 1), 100)));
        return PageResponse.from(result, MessageResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> sent(int page, int size) {
        var result = messageRepository.findBySenderIdOrderBySentAtDesc(SecurityUtils.currentUserId(),
                PageRequest.of(page, Math.min(Math.max(size, 1), 100)));
        return PageResponse.from(result, MessageResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> conversation(Long otherUserId, int page, int size) {
        return PageResponse.from(messageRepository.conversation(SecurityUtils.currentUserId(), otherUserId,
                PageRequest.of(page, Math.min(Math.max(size, 1), 100))), MessageResponse::from);
    }

    @Transactional
    public void markRead(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Message not found"));
        if (!message.getRecipient().getId().equals(SecurityUtils.currentUserId())) {
            throw ApiException.forbidden("Only the recipient can mark this message as read");
        }
        message.setRead(true);
        messageRepository.save(message);
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        return messageRepository.countByRecipientIdAndReadFalse(SecurityUtils.currentUserId());
    }

    private User currentUser() {
        return userRepository.findById(SecurityUtils.currentUserId())
                .orElseThrow(() -> ApiException.notFound("Current user not found"));
    }
}
