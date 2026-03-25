package com.finsight.controller;

import com.finsight.model.*;
import com.finsight.payload.ApiResponse;
import com.finsight.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired private NotificationRepository notifRepo;
    @Autowired private UserRepository userRepo;

    @GetMapping
    public ApiResponse<List<Notification>> getAll(@AuthenticationPrincipal UserDetails ud) {
        User user = userRepo.findByUsername(ud.getUsername()).orElseThrow();
        return ApiResponse.success("Notifications fetched", notifRepo.findByUserOrderByCreatedAtDesc(user));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount(@AuthenticationPrincipal UserDetails ud) {
        User user = userRepo.findByUsername(ud.getUsername()).orElseThrow();
        return ApiResponse.success("Unread count", notifRepo.countByUserAndIsReadFalse(user));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<String> markRead(@PathVariable Long id) {
        notifRepo.findById(id).ifPresent(n -> { n.setIsRead(true); notifRepo.save(n); });
        return ApiResponse.success("Marked as read", "OK");
    }
}
