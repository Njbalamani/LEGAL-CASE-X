package com.legalcasex.notifications.dto;

import com.legalcasex.common.enums.Enums.NotificationChannel;
import com.legalcasex.common.enums.Enums.NotificationType;
import com.legalcasex.notifications.entity.Notification;

import java.time.Instant;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(Long id, String title, String message, NotificationType type,
                                       NotificationChannel channel, boolean read, String link,
                                       Instant createdAt) {
        public static NotificationResponse from(Notification n) {
            return new NotificationResponse(n.getId(), n.getTitle(), n.getMessage(), n.getType(),
                    n.getChannel(), n.isRead(), n.getLink(), n.getCreatedAt());
        }
    }
}
