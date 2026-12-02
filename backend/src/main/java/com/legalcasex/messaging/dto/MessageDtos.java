package com.legalcasex.messaging.dto;

import com.legalcasex.common.enums.Enums.Role;
import com.legalcasex.messaging.entity.Message;
import com.legalcasex.users.entity.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class MessageDtos {

    private MessageDtos() {
    }

    public record SendMessageRequest(
            @NotNull Long recipientId,
            @NotBlank @Size(max = 200) String subject,
            @NotBlank @Size(max = 4000) String body
    ) {
    }

    public record MessageResponse(Long id, Long senderId, String senderName, Long recipientId,
                                  String recipientName, String subject, String body, boolean read,
                                  Instant sentAt) {
        public static MessageResponse from(Message m) {
            return new MessageResponse(m.getId(), m.getSender().getId(), m.getSender().getFullName(),
                    m.getRecipient().getId(), m.getRecipient().getFullName(), m.getSubject(),
                    m.getBody(), m.isRead(), m.getSentAt());
        }
    }

    public record ContactResponse(Long id, String fullName, String email, Role role) {
        public static ContactResponse from(User user) {
            return new ContactResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
        }
    }
}
