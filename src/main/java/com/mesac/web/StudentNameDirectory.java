package com.mesac.web;

import com.mesac.model.ConferenceRecord;
import com.mesac.model.Player;
import com.mesac.repository.ConferenceRecordRepository;
import com.mesac.repository.PlayerRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Gives StudentNames the list of student names to look for in recaps:
 * every roster player and every record holder. Re-read at most every 30 seconds.
 */
@Component
public class StudentNameDirectory {

    private static final long REFRESH_MS = 30_000;

    private final PlayerRepository players;
    private final ConferenceRecordRepository records;
    private volatile List<String> cached = List.of();
    private volatile long loadedAt = 0;

    public StudentNameDirectory(PlayerRepository players, ConferenceRecordRepository records) {
        this.players = players;
        this.records = records;
        StudentNames.knownNames = this::names;
    }

    private List<String> names() {
        long now = System.currentTimeMillis();
        if (now - loadedAt > REFRESH_MS) {
            List<String> list = new ArrayList<>();
            for (Player p : players.findAll()) list.add(p.getName());
            for (ConferenceRecord r : records.findAll()) list.add(r.getHolder());
            cached = list;
            loadedAt = now;
        }
        return cached;
    }
}
