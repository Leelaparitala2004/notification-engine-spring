package com.cyepro.notification.service;

import com.cyepro.notification.model.Notification;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DeduplicationService {

    private final Map<String, CacheEntry> dedupCache = new ConcurrentHashMap<>();
    private static final long EXACT_TTL_MS = 60 * 60 * 1000; // 1 hour
    private static final long NEAR_TTL_MS = 5 * 60 * 1000;   // 5 minutes

    private static class CacheEntry {
        long expiresAt;
        CacheEntry(long expiresAt) { this.expiresAt = expiresAt; }
    }

    public DeduplicationService() {
        // Start cleanup thread
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5 * 60 * 1000); // 5 minutes
                    cleanExpiredCache();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }

    private void cleanExpiredCache() {
        long now = System.currentTimeMillis();
        dedupCache.entrySet().removeIf(entry -> now > entry.getValue().expiresAt);
    }

    private String getExactHash(Notification notification) {
        String str = notification.getUserId() + "|" +
                notification.getEventType() + "|" +
                notification.getMessage() + "|" +
                notification.getChannel();
        return hashString(str);
    }

    private String getNearHash(Notification notification) {
        String str = notification.getUserId() + "|" +
                notification.getEventType() + "|" +
                notification.getSource();
        return hashString(str);
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Hashing algorithm not found", e);
        }
    }

    public DedupResult check(Notification notification) {
        long now = System.currentTimeMillis();

        // Check explicit dedupe_key
        if (notification.getDedupeKey() != null) {
            String key = "dedup_key:" + notification.getDedupeKey();
            CacheEntry entry = dedupCache.get(key);
            if (entry != null && now < entry.expiresAt) {
                return new DedupResult(true, "explicit_dedupe_key");
            }
        }

        // Check exact hash
        String exactHash = getExactHash(notification);
        String exactKey = "exact:" + exactHash;
        CacheEntry exactEntry = dedupCache.get(exactKey);
        if (exactEntry != null && now < exactEntry.expiresAt) {
            return new DedupResult(true, "exact_duplicate");
        }

        // Check near hash
        String nearHash = getNearHash(notification);
        String nearKey = "near:" + nearHash;
        CacheEntry nearEntry = dedupCache.get(nearKey);
        if (nearEntry != null && now < nearEntry.expiresAt) {
            return new DedupResult(true, "near_duplicate");
        }

        return new DedupResult(false, null);
    }

    public void register(Notification notification) {
        long now = System.currentTimeMillis();

        if (notification.getDedupeKey() != null) {
            dedupCache.put("dedup_key:" + notification.getDedupeKey(),
                    new CacheEntry(now + EXACT_TTL_MS));
        }

        String exactHash = getExactHash(notification);
        dedupCache.put("exact:" + exactHash, new CacheEntry(now + EXACT_TTL_MS));

        String nearHash = getNearHash(notification);
        dedupCache.put("near:" + nearHash, new CacheEntry(now + NEAR_TTL_MS));
    }

    public static class DedupResult {
        private final boolean isDuplicate;
        private final String reason;

        public DedupResult(boolean isDuplicate, String reason) {
            this.isDuplicate = isDuplicate;
            this.reason = reason;
        }

        public boolean isDuplicate() { return isDuplicate; }
        public String getReason() { return reason; }
    }
}