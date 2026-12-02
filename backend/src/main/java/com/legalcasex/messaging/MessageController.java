package com.legalcasex.messaging;

import com.legalcasex.common.PageResponse;
import com.legalcasex.messaging.dto.MessageDtos.ContactResponse;
import com.legalcasex.messaging.dto.MessageDtos.MessageResponse;
import com.legalcasex.messaging.dto.MessageDtos.SendMessageRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/contacts")
    public List<ContactResponse> contacts() {
        return messageService.contacts();
    }

    @GetMapping("/inbox")
    public PageResponse<MessageResponse> inbox(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        return messageService.inbox(page, size);
    }

    @GetMapping("/sent")
    public PageResponse<MessageResponse> sent(@RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return messageService.sent(page, size);
    }

    @GetMapping("/conversation/{userId}")
    public PageResponse<MessageResponse> conversation(@PathVariable Long userId,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return messageService.conversation(userId, page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount() {
        return Map.of("count", messageService.unreadCount());
    }

    @PostMapping
    public ResponseEntity<MessageResponse> send(@Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.send(request));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id) {
        messageService.markRead(id);
        return ResponseEntity.noContent().build();
    }
}
