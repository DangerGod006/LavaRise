package com.d4nger.lavarise.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/util/TimeUtil.class */
public class TimeUtil {
    private static final Pattern TIME_PATTERN = Pattern.compile("(?:(\\d+)h)?\\s*(?:(\\d+)m)?\\s*(?:(\\d+)s)?", 2);

    public static long parseToTicks(String input) {
        if (input == null || input.isEmpty()) {
            return -1L;
        }
        Matcher matcher = TIME_PATTERN.matcher(input.trim().toLowerCase());
        if (!matcher.matches()) {
            return -1L;
        }
        long totalSeconds = 0;
        String hours = matcher.group(1);
        String minutes = matcher.group(2);
        String seconds = matcher.group(3);
        if (hours != null) {
            totalSeconds = 0 + (Long.parseLong(hours) * 3600);
        }
        if (minutes != null) {
            totalSeconds += Long.parseLong(minutes) * 60;
        }
        if (seconds != null) {
            totalSeconds += Long.parseLong(seconds);
        }
        if (totalSeconds == 0) {
            return -1L;
        }
        return totalSeconds * 20;
    }

    public static String formatSeconds(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("m ");
        }
        if (seconds > 0 || sb.isEmpty()) {
            sb.append(seconds).append("s");
        }
        return sb.toString().trim();
    }

    public static String formatTicks(long ticks) {
        return formatSeconds(ticks / 20);
    }

    public static String formatMillis(long millis) {
        if (millis <= 0) {
            return "0s";
        }
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append("h ");
        }
        if (minutes > 0) {
            sb.append(minutes).append("m ");
        }
        if (seconds > 0 || sb.isEmpty()) {
            sb.append(seconds).append("s");
        }
        return sb.toString().trim();
    }
}
