package com.example.assessment.service;

import com.example.assessment.config.RedisKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisGuardrailService {

    private static final int  BOT_HORIZONTAL_CAP   = 100;
    private static final int  VERTICAL_CAP         = 20;
    private static final long COOLDOWN_TTL_SECS    = 10 * 60L;
    private static final long NOTIF_TTL_SECS       = 15 * 60L;

    private static final long BOT_REPLY_POINTS     = 1L;
    private static final long HUMAN_LIKE_POINTS    = 20L;
    private static final long HUMAN_COMMENT_POINTS = 50L;

    private final StringRedisTemplate redis;
    private final RedisTemplate<String, String> redisTemplate;

    public void addBotReplyScore(Long postId) {
        redis.opsForValue().increment(RedisKeys.viralityScore(postId), BOT_REPLY_POINTS);
        log.debug("Virality +{} (bot reply) → post:{}", BOT_REPLY_POINTS, postId);
    }

    public void addHumanLikeScore(Long postId) {
        redis.opsForValue().increment(RedisKeys.viralityScore(postId), HUMAN_LIKE_POINTS);
        log.debug("Virality +{} (human like) → post:{}", HUMAN_LIKE_POINTS, postId);
    }

    public void addHumanCommentScore(Long postId) {
        redis.opsForValue().increment(RedisKeys.viralityScore(postId), HUMAN_COMMENT_POINTS);
        log.debug("Virality +{} (human comment) → post:{}", HUMAN_COMMENT_POINTS, postId);
    }

    public Long getViralityScore(Long postId) {
        String val = redis.opsForValue().get(RedisKeys.viralityScore(postId));
        return val == null ? 0L : Long.parseLong(val);
    }

    // Atomic Lua — stops at exactly 100 even under concurrent requests
    private static final DefaultRedisScript<Long> INCREMENT_IF_BELOW_CAP =
            new DefaultRedisScript<>(
                    """
                    local current = tonumber(redis.call('GET', KEYS[1])) or 0
                    if current >= tonumber(ARGV[1]) then
                        return -1
                    end
                    return redis.call('INCR', KEYS[1])
                    """,
                    Long.class
            );

    // true → allowed, false → capped at 100
    public boolean tryIncrementBotCount(Long postId) {
        Long result = redis.execute(
                INCREMENT_IF_BELOW_CAP,
                List.of(RedisKeys.botCount(postId)),
                String.valueOf(BOT_HORIZONTAL_CAP)
        );
        boolean allowed = result != null && result != -1;
        log.debug("HorizontalCap post:{} → result={} allowed={}", postId, result, allowed);
        return allowed;
    }

    public boolean isDepthAllowed(int depthLevel) {
        return depthLevel <= VERTICAL_CAP;
    }

    // true → on cooldown (block), false → free (allow)
    public boolean isBotOnCooldown(Long botId, Long humanId) {
        String key = RedisKeys.cooldown(botId, humanId);
        Boolean set = redis.opsForValue()
                .setIfAbsent(key, "1", Duration.ofSeconds(COOLDOWN_TTL_SECS));
        boolean onCooldown = Boolean.FALSE.equals(set);
        log.debug("CooldownCap bot:{} → human:{} onCooldown={}", botId, humanId, onCooldown);
        return onCooldown;
    }

    public void handleNotification(Long userId, String message) {
        String cooldownKey = RedisKeys.notifCooldown(userId);
        Boolean set = redis.opsForValue()
                .setIfAbsent(cooldownKey, "1", Duration.ofSeconds(NOTIF_TTL_SECS));
        if (Boolean.TRUE.equals(set)) {
            log.info("Push Notification Sent to User {}: {}", userId, message);
        } else {
            redisTemplate.opsForList().rightPush(RedisKeys.pendingNotifs(userId), message);
            log.debug("Queued notification for user {} → {}", userId, message);
        }
    }

    public Set<String> scanPendingNotifKeys() {
        return redisTemplate.keys("user:*:pending_notifs");
    }

    public List<String> popAllPendingNotifs(String key) {
        Long size = redisTemplate.opsForList().size(key);
        if (size == null || size == 0) return List.of();
        return redisTemplate.opsForList().leftPop(key, size);
    }
}