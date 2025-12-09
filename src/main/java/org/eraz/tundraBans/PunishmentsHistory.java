package org.eraz.tundraBans;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

public class PunishmentsHistory {

    private static final ConcurrentMap<String, PlayerRecord> records = new ConcurrentHashMap<>();
    private static final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static File bansFile;
    private static YamlConfiguration bansConfig;

    public static void init(File dataFolder) {
        bansFile = new File(dataFolder, "bans.yml");
        bansConfig = YamlConfiguration.loadConfiguration(bansFile);
        loadBans();
    }

    private static void saveBans() {
        for (Map.Entry<String, PlayerRecord> entry : records.entrySet()) {
            String name = entry.getKey();
            PlayerRecord r = entry.getValue();
            bansConfig.set(name + ".banned", r.banned);
            bansConfig.set(name + ".banReason", r.banReason);
            bansConfig.set(name + ".tempbanUntil", r.tempbanUntil == null ? null : r.tempbanUntil.toString());
            bansConfig.set(name + ".warns", r.warns);
            bansConfig.set(name + ".lastWarnReason", r.lastWarnReason);
            bansConfig.set(name + ".history", r.history);
        }
        try {
            bansConfig.save(bansFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void loadBans() {
        records.clear();
        for (String name : bansConfig.getKeys(false)) {
            PlayerRecord r = new PlayerRecord();
            r.banned = bansConfig.getBoolean(name + ".banned", false);
            r.banReason = bansConfig.getString(name + ".banReason", null);
            String until = bansConfig.getString(name + ".tempbanUntil", null);
            r.tempbanUntil = until == null ? null : LocalDateTime.parse(until);
            r.warns = bansConfig.getInt(name + ".warns", 0);
            r.lastWarnReason = bansConfig.getString(name + ".lastWarnReason", null);
            r.history.addAll(bansConfig.getStringList(name + ".history"));
            records.put(name, r);
        }
    }

    public static List<String> getHistory(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        if (r == null) return Collections.emptyList();
        synchronized (r) {
            return new ArrayList<>(r.history);
        }
    }

    public static String getFormattedHistory(String playerName) {
        List<String> history = getHistory(playerName);
        if (history.isEmpty()) {
            return "No history for " + playerName;
        }
        return String.join("\n", history);
    }

    public static boolean isBanned(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        if (r == null) return false;
        synchronized (r) {
            if (r.tempbanUntil != null && LocalDateTime.now().isAfter(r.tempbanUntil)) {
                r.banned = false;
                r.tempbanUntil = null;
            }
            return r.banned;
        }
    }

    public static String getBanReason(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        if (r == null) return null;
        synchronized (r) {
            if (r.tempbanUntil != null && LocalDateTime.now().isAfter(r.tempbanUntil)) {
                r.banned = false;
                r.tempbanUntil = null;
                return null;
            }
            return r.banReason;
        }
    }

    public static LocalDateTime getTempbanUntil(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        if (r == null) return null;
        synchronized (r) {
            return r.tempbanUntil;
        }
    }

    public static void ban(String playerName, String reason) {
        PlayerRecord r = records.computeIfAbsent(playerName.toLowerCase(), k -> new PlayerRecord());
        synchronized (r) {
            String entry = "Ban: " + dtf.format(LocalDateTime.now()) + " Reason: " + (reason == null || reason.isBlank() ? "No reason" : reason);
            r.history.add(entry);
            r.banned = true;
            r.banReason = reason;
            r.tempbanUntil = null;
        }
        saveBans();
    }

    public static void unban(String playerName) {
        PlayerRecord r = records.computeIfAbsent(playerName.toLowerCase(), k -> new PlayerRecord());
        synchronized (r) {
            String entry = "Unban: " + dtf.format(LocalDateTime.now());
            r.history.add(entry);
            r.banned = false;
            r.banReason = null;
            r.tempbanUntil = null;
        }
        saveBans();
    }

    public static void tempban(String playerName, String duration, String reason) {
        PlayerRecord r = records.computeIfAbsent(playerName.toLowerCase(), k -> new PlayerRecord());
        LocalDateTime until = parseDuration(duration);
        synchronized (r) {
            String entry = "TempBan: " + dtf.format(LocalDateTime.now()) + " Until: " + (until == null ? "unknown" : dtf.format(until))
                    + " Reason: " + (reason == null || reason.isBlank() ? "No reason" : reason);
            r.history.add(entry);
            r.banned = true;
            r.banReason = reason;
            r.tempbanUntil = until;
        }
        saveBans();
    }

    public static void warn(String playerName, String reason) {
        PlayerRecord r = records.computeIfAbsent(playerName.toLowerCase(), k -> new PlayerRecord());
        synchronized (r) {
            String entry = "Warn: " + dtf.format(LocalDateTime.now()) + " Reason: " + (reason == null || reason.isBlank() ? "No reason" : reason);
            r.history.add(entry);
            r.warns++;
            r.lastWarnReason = reason;
        }
        saveBans();
    }

    public static void unwarn(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        if (r == null) return;
        synchronized (r) {
            if (r.warns > 0) {
                String entry = "Unwarn: " + dtf.format(LocalDateTime.now());
                r.history.add(entry);
                r.warns--;
            }
        }
        saveBans();
    }

    public static int getWarns(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        return r == null ? 0 : r.warns;
    }

    public static String getLastWarnReason(String playerName) {
        PlayerRecord r = records.get(playerName.toLowerCase());
        return r == null ? null : r.lastWarnReason;
    }

    // Parses duration like "1d2h30m" into LocalDateTime
    private static LocalDateTime parseDuration(String duration) {
        if (duration == null || duration.isBlank()) return null;
        int days = 0, hours = 0, minutes = 0;
        String d = duration.toLowerCase();
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)d").matcher(d);
            if (m.find()) days = Integer.parseInt(m.group(1));
            m = java.util.regex.Pattern.compile("(\\d+)h").matcher(d);
            if (m.find()) hours = Integer.parseInt(m.group(1));
            m = java.util.regex.Pattern.compile("(\\d+)m").matcher(d);
            if (m.find()) minutes = Integer.parseInt(m.group(1));
            return LocalDateTime.now().plusDays(days).plusHours(hours).plusMinutes(minutes);
        } catch (Exception e) {
            return null;
        }
    }

    private static class PlayerRecord {
        final List<String> history = new ArrayList<>();
        boolean banned = false;
        String banReason = null;
        LocalDateTime tempbanUntil = null;
        int warns = 0;
        String lastWarnReason = null;
    }
}