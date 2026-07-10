package com.repair.modules.diagnosis.service;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SessionStore {

    private final ConcurrentMap<String, SessionInfo> sessions = new ConcurrentHashMap<>();

    @Data
    public static class PhotoInfo {
        private String filename;
        private String url;
        private Instant uploadedAt;
    }

    @Data
    public static class SessionInfo {
        private String sessionId;
        private final List<PhotoInfo> photos = new ArrayList<>();
        private Instant createdAt = Instant.now();
    }

    public String createSession() {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        SessionInfo info = new SessionInfo();
        info.setSessionId(sessionId);
        sessions.put(sessionId, info);
        log.debug("Created upload session: {}", sessionId);
        return sessionId;
    }

    public void addPhoto(String sessionId, String filename, String url) {
        SessionInfo info = sessions.get(sessionId);
        if (info == null) {
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }
        PhotoInfo photo = new PhotoInfo();
        photo.setFilename(filename);
        photo.setUrl(url);
        photo.setUploadedAt(Instant.now());
        info.photos.add(photo);
        log.debug("Photo added to session {}: {}", sessionId, filename);
    }

    public List<PhotoInfo> getPhotos(String sessionId) {
        SessionInfo info = sessions.get(sessionId);
        if (info == null) return List.of();
        return List.copyOf(info.photos);
    }

    /**
     * 每 10 分钟清理超过 30 分钟的会话
     */
    @Scheduled(fixedRate = 600000)
    public void cleanup() {
        Instant cutoff = Instant.now().minusSeconds(1800);
        sessions.entrySet().removeIf(entry -> entry.getValue().getCreatedAt().isBefore(cutoff));
        log.debug("Session cleanup done, active sessions: {}", sessions.size());
    }
}
