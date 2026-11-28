package org.vine.vclans.util;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.systemDefault());
    private static final Pattern NUMBER_ONLY_PATTERN = Pattern.compile("^\\d+(?:[.,]\\d+)?$");
    private static final Pattern DURATION_TOKEN_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*([dhms])");
    private static final long MAX_DURATION_MS = 365L * 86_400_000L;

    private TimeUtil() {}

    public static String formatDuration(long seconds) {
        if (seconds <= 0) return "0s";
        Duration d = Duration.ofSeconds(seconds);
        long days = d.toDays();
        long hours = d.toHours() % 24;
        long minutes = d.toMinutes() % 60;
        long secs = d.getSeconds() % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (secs > 0 || sb.length() == 0) sb.append(secs).append("s");

        return sb.toString().trim();
    }

    public static String formatDate(Instant instant) {
        if (instant == null) return "Nunca";
        return DATE_FORMATTER.format(instant);
    }

    /**
     * Converte textos de duração (ex: "2", "2h", "30m", "1d", "1h30m") para milissegundos.
     * Números puros são interpretados em horas. Retorna -1 se inválido.
     */
    public static long parseDurationMillis(String raw) {
        if (raw == null) return -1L;
        String input = raw.trim().toLowerCase(Locale.ROOT);
        if (input.isEmpty()) return -1L;

        if (NUMBER_ONLY_PATTERN.matcher(input).matches()) {
            try {
                double hours = Double.parseDouble(input.replace(',', '.'));
                if (!Double.isFinite(hours) || hours <= 0.0) return -1L;
                double msDouble = hours * 3_600_000.0;
                if (msDouble > MAX_DURATION_MS) return MAX_DURATION_MS;
                long ms = Math.round(msDouble);
                return ms > 0L ? ms : -1L;
            } catch (NumberFormatException ignored) {
                return -1L;
            }
        }

        Matcher matcher = DURATION_TOKEN_PATTERN.matcher(input);
        double totalMs = 0.0;
        int lastEnd = 0;
        while (matcher.find()) {
            if (!input.substring(lastEnd, matcher.start()).trim().isEmpty()) {
                return -1L;
            }
            double value;
            try {
                value = Double.parseDouble(matcher.group(1).replace(',', '.'));
            } catch (NumberFormatException ignored) {
                return -1L;
            }
            if (!Double.isFinite(value) || value <= 0.0) {
                return -1L;
            }
            long unitMs = switch (matcher.group(2)) {
                case "d" -> 86_400_000L;
                case "h" -> 3_600_000L;
                case "m" -> 60_000L;
                case "s" -> 1_000L;
                default -> 0L;
            };
            totalMs += value * unitMs;
            lastEnd = matcher.end();
        }

        if (lastEnd == 0 || !input.substring(lastEnd).trim().isEmpty()) {
            return -1L;
        }
        if (!Double.isFinite(totalMs) || totalMs <= 0.0) {
            return -1L;
        }
        if (totalMs > MAX_DURATION_MS) {
            return MAX_DURATION_MS;
        }
        long result = Math.round(totalMs);
        return result > 0L ? result : -1L;
    }

    /**
     * Converte multiplicador (ex: "2", "2x", "2.5x") no intervalo (1.0, 10.0].
     * Retorna -1.0 se inválido.
     */
    public static double parseMultiplier(String raw) {
        if (raw == null) return -1.0;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.endsWith("x")) {
            clean = clean.substring(0, clean.length() - 1).trim();
        }
        if (clean.isEmpty()) return -1.0;
        try {
            double val = Double.parseDouble(clean.replace(',', '.'));
            if (!Double.isFinite(val) || val <= 1.0 || val > 10.0) {
                return -1.0;
            }
            return val;
        } catch (NumberFormatException ignored) {
            return -1.0;
        }
    }

    public static String formatMultiplier(double mult) {
        if (!Double.isFinite(mult) || mult <= 1.0) {
            return "1x";
        }
        double roundedInt = Math.rint(mult);
        if (Math.abs(mult - roundedInt) < 1e-6) {
            return ((long) roundedInt) + "x";
        }
        String formatted = String.format(Locale.US, "%.2f", mult);
        while (formatted.contains(".") && (formatted.endsWith("0") || formatted.endsWith("."))) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        return formatted + "x";
    }
}

