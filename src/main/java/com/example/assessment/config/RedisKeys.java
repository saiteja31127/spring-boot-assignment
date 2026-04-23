package com.example.assessment.config;

public final class RedisKeys {

    private RedisKeys() {}

    // "post:{id}:virality_score"
    public static String viralityScore(Long postId) {
        return "post:" + postId + ":virality_score";
    }

    // "post:{id}:bot_count"
    public static String botCount(Long postId) {
        return "post:" + postId + ":bot_count";
    }

    // "cooldown:bot_{id}:human_{id}"
    public static String cooldown(Long botId, Long humanId) {
        return "cooldown:bot_" + botId + ":human_" + humanId;
    }

    // "notif_cooldown:user_{id}"
    public static String notifCooldown(Long userId) {
        return "notif_cooldown:user_" + userId;
    }

    // "user:{id}:pending_notifs"
    public static String pendingNotifs(Long userId) {
        return "user:" + userId + ":pending_notifs";
    }
}