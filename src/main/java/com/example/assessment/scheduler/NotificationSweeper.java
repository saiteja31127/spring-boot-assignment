package com.example.assessment.scheduler;

import com.example.assessment.service.RedisGuardrailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

// Batches bot interaction notifications every 5 min (15 min in production)
@Slf4j
@Component
public class NotificationSweeper {

    @Autowired
    private RedisGuardrailService redisGuardrail;

    @Scheduled(fixedDelay = 300000)
    public void sweep() {

        log.info("===== NotificationSweeper: Starting sweep =====");

        Set<String> keys = redisGuardrail.scanPendingNotifKeys();

        if (keys == null || keys.isEmpty()) {
            log.info("NotificationSweeper: No pending notifications found.");
            return;
        }

        for (String key : keys) {

            // "user:{id}:pending_notifs" → index 1 = userId
            String userId = key.split(":")[1];

            List<String> notifications = redisGuardrail.popAllPendingNotifs(key);

            if (notifications == null || notifications.isEmpty()) continue;

            String first = notifications.get(0);
            int othersCount = notifications.size() - 1;

            String summary = othersCount > 0
                    ? first + " and [" + othersCount + "] others interacted with your posts."
                    : first;

            log.info("Summarised Push Notification for user {}: {}", userId, summary);
        }

        log.info("===== NotificationSweeper: Sweep complete =====");
    }
}