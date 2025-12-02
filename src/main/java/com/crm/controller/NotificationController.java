package com.crm.controller;

import com.crm.entity.Notification;
import com.crm.service.NotificationService;
import com.crm.util.AuthenticationUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
@PreAuthorize("hasAnyRole('Admin','Manager','Sales Rep','User')")
public class NotificationController {

    private final NotificationService notificationService;
    private final AuthenticationUtils authenticationUtils;

    public NotificationController(NotificationService notificationService,
                                  AuthenticationUtils authenticationUtils) {
        this.notificationService = notificationService;
        this.authenticationUtils = authenticationUtils;
    }

    @GetMapping("/unread")
    public ResponseEntity<?> getUnread(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        List<Notification> notifications = notificationService.getUnread(orgId, memberId);
        return ResponseEntity.ok(notifications.stream().map(NotificationDto::fromEntity).collect(Collectors.toList()));
    }

    @GetMapping
    public ResponseEntity<?> getAll(Authentication authentication, HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        List<Notification> notifications = notificationService.getAll(orgId, memberId);
        return ResponseEntity.ok(notifications.stream().map(NotificationDto::fromEntity).collect(Collectors.toList()));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable("id") Long id,
                                      Authentication authentication,
                                      HttpServletRequest request) {
        Long orgId = authenticationUtils.getOrgIdFromAuthentication(authentication, request);
        Long memberId = authenticationUtils.getMemberIdFromAuthentication(authentication, request);
        notificationService.markAsRead(orgId, memberId, id);
        return ResponseEntity.ok().build();
    }

    // Simple DTO nested class for response
    public static class NotificationDto {
        public Long notificationId;
        public String type;
        public String title;
        public String body;
        public String dataJson;
        public boolean read;
        public String createdAt;

        public static NotificationDto fromEntity(Notification n) {
            NotificationDto dto = new NotificationDto();
            dto.notificationId = n.getNotificationId();
            dto.type = n.getType();
            dto.title = n.getTitle();
            dto.body = n.getBody();
            dto.dataJson = n.getDataJson();
            dto.read = n.isRead();
            dto.createdAt = n.getCreatedAt() != null ? n.getCreatedAt().toString() : null;
            return dto;
        }
    }
}
