package com.fixforward.identity.controller;

import java.util.UUID;

import com.fixforward.identity.dto.NotificationContactResponse;
import com.fixforward.identity.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/users")
public class InternalNotificationContactController {
    private final UserService userService;

    public InternalNotificationContactController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}/notification-contact")
    public ResponseEntity<NotificationContactResponse> getNotificationContact(
            @PathVariable UUID userId) {
        return ResponseEntity.ok(userService.getNotificationContact(userId));
    }
}
