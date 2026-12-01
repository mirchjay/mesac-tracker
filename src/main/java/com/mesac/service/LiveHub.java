package com.mesac.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mesac.web.StudentNames;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pushes live updates to every open page and big screen using Server-Sent Events.
 *
 * Each open page is remembered with whether its viewer was logged in. Every update is turned into
 * JSON twice: once for coaches and admins (full student names) and once for the public (initials),
 * and each page gets its own copy.
 *
 * Event names sent: "match", "match-deleted", "event", "poll", "teams", "sports", "records",
 * "players", "report", "report-deleted", "ping".
 */
@Component
public class LiveHub {

    /** Open pages: true = a logged-in coach or admin. */
    private final Map<SseEmitter, Boolean> emitters = new ConcurrentHashMap<>();
    private final ObjectMapper json;

    public LiveHub(ObjectMapper json) {
        this.json = json;
    }

    public SseEmitter subscribe(boolean staff) {
        SseEmitter emitter = new SseEmitter(0L); // 0 = never time out
        emitters.put(emitter, staff);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("hello").data(Map.of("clients", emitters.size()), MediaType.APPLICATION_JSON));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void publish(String eventName, Object payload) {
        String forStaff = StudentNames.as(true, () -> toJson(payload));
        String forPublic = StudentNames.as(false, () -> toJson(payload));
        emitters.forEach((emitter, staff) -> {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(staff ? forStaff : forPublic, MediaType.APPLICATION_JSON));
            } catch (Exception ex) {
                // Browser tab was closed - forget it.
                emitters.remove(emitter);
            }
        });
    }

    private String toJson(Object payload) {
        try {
            return json.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new IllegalStateException("Couldn't turn a live update into JSON", ex);
        }
    }

    public int clientCount() {
        return emitters.size();
    }

    /** Small ping every 20s so proxies and browsers keep the connection open. */
    @Scheduled(fixedRate = 20000)
    public void heartbeat() {
        publish("ping", Map.of("clients", emitters.size()));
    }
}
