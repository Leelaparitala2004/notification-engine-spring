package com.cyepro.notification.service;

import com.cyepro.notification.model.Notification;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FatigueService {

    private final Map<String, CounterEntry> counters = new ConcurrentHashMap<>();

    private static final Map<String, Integer> CHANNEL_LIMITS = Map.of(
            "push", 20,
            "sms", 5,
            "email", 10,
            "in_app", 50
    );

    private static final int GLOBAL_LIMIT = 30;

    private static final Map<String, Long> COOLDOWNS_MS = Map.of(
            "promo", 6 * 60 * 60 * 1000L,
            "marketing", 12 * 60 * 60 * 1000L,
            "reminder", 15 * 60 * 1000L
    );

    private static class CounterEntry {
        int count;
        long resetAt;
        CounterEntry(int count, long resetAt) {
            this.count = count;
            this.resetAt = resetAt;
        }
    }

    private CounterEntry getOrCreate(String key, long windowMs) {
        long now = System.currentTimeMillis();
        CounterEntry entry = counters.get(key);
        if (entry == null || now > entry.resetAt) {
            entry = new CounterEntry(0, now + windowMs);
            counters.put(key, entry);
        }
        return entry;
    }

    public FatigueResult check(Notification notification) {
        String userId = notification.getUserId();
        String channel = notification.getChannel();
        String eventType = notification.getEventType();
        long now = System.currentTimeMillis();

        // Check cooldown for spammy event types
        if (COOLDOWNS_MS.containsKey(eventType)) {
            String cooldownKey = "cooldown:" + userId + ":" + eventType;
            CounterEntry entry = counters.get(cooldownKey);
            if (entry != null && now < entry.resetAt) {
                long waitMinutes = (entry.resetAt - now) / 60000;
                return new FatigueResult(true, eventType + "_cooldown", waitMinutes);
            }
        }

        // Check per-channel limit
        String channelKey = "channel:" + userId + ":" + channel;
        CounterEntry channelCounter = getOrCreate(channelKey, 60 * 60 * 1000);
        if (channelCounter.count >= CHANNEL_LIMITS.getOrDefault(channel, 20)) {
            return new FatigueResult(true, channel + "_hourly_limit", null);
        }

        // Check global limit
        String globalKey = "global:" + userId;
        CounterEntry globalCounter = getOrCreate(globalKey, 60 * 60 * 1000);
        if (globalCounter.count >= GLOBAL_LIMIT) {
            return new FatigueResult(true, "global_hourly_limit", null);
        }

        return new FatigueResult(false, null, null);
    }

    public void register(Notification notification) {
        String userId = notification.getUserId();
        String channel = notification.getChannel();
        String eventType = notification.getEventType();
        long now = System.currentTimeMillis();

        // Increment channel counter
        String channelKey = "channel:" + userId + ":" + channel;
        CounterEntry channelCounter = getOrCreate(channelKey, 60 * 60 * 1000);
        channelCounter.count++;

        // Increment global counter
        String globalKey = "global:" + userId;
        CounterEntry globalCounter = getOrCreate(globalKey, 60 * 60 * 1000);
        globalCounter.count++;

        // Set cooldown for spam-type events
        if (COOLDOWNS_MS.containsKey(eventType)) {
            String cooldownKey = "cooldown:" + userId + ":" + eventType;
            counters.put(cooldownKey, new CounterEntry(1, now + COOLDOWNS_MS.get(eventType)));
        }
    }

    public static class FatigueResult {
        private final boolean limited;
        private final String reason;
        private final Long waitMinutes;

        public FatigueResult(boolean limited, String reason, Long waitMinutes) {
            this.limited = limited;
            this.reason = reason;
            this.waitMinutes = waitMinutes;
        }

        public boolean isLimited() { return limited; }
        public String getReason() { return reason; }
        public Long getWaitMinutes() { return waitMinutes; }
    }
}