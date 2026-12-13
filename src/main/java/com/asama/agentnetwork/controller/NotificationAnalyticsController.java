package com.asama.agentnetwork.controller;

import com.asama.agentnetwork.service.NotificationAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class NotificationAnalyticsController {

    private final NotificationAnalyticsService analyticsService;

    public NotificationAnalyticsController(
            NotificationAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/notifications")
    public ResponseEntity<Map<String, Object>> getNotificationAnalytics() {

        return ResponseEntity.ok(
                analyticsService.getNotificationPerformance()
        );
    }
}