package com.example.demo.util;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.*;

/**
 * Shared utility for parsing, serializing, and comparing multiple [startDate, endDate] ranges.
 */
public final class DateRangeHelper {

    public record DateRange(LocalDate startDate, LocalDate endDate) {
        public LocalDate effectiveEnd() {
            return endDate != null && !endDate.isBefore(startDate) ? endDate : startDate;
        }
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private DateRangeHelper() {}

    public static List<DateRange> parseFromBody(Object rawRanges, LocalDate fallbackStart, LocalDate fallbackEnd) {
        List<DateRange> list = new ArrayList<>();
        if (rawRanges instanceof Collection<?> col) {
            for (Object item : col) {
                if (item instanceof Map<?, ?> m) {
                    LocalDate s = parseDate(m.get("startDate"));
                    if (s == null) s = parseDate(m.get("start"));
                    if (s == null) s = parseDate(m.get("eventDate"));
                    LocalDate e = parseDate(m.get("endDate"));
                    if (e == null) e = parseDate(m.get("end"));
                    if (e == null) e = parseDate(m.get("eventEndDate"));
                    if (s != null) {
                        if (e != null && e.isBefore(s)) {
                            throw new IllegalArgumentException("End date (" + e + ") cannot be before start date (" + s + ").");
                        }
                        list.add(new DateRange(s, e != null ? e : s));
                    }
                }
            }
        }
        if (list.isEmpty() && fallbackStart != null) {
            LocalDate effEnd = fallbackEnd != null && !fallbackEnd.isBefore(fallbackStart) ? fallbackEnd : fallbackStart;
            list.add(new DateRange(fallbackStart, effEnd));
        }
        return list;
    }

    public static List<DateRange> parseJson(String json, LocalDate fallbackStart, LocalDate fallbackEnd) {
        List<DateRange> list = new ArrayList<>();
        if (json != null && !json.isBlank()) {
            try {
                List<Map<String, String>> raw = MAPPER.readValue(json, new TypeReference<>() {});
                for (Map<String, String> m : raw) {
                    LocalDate s = parseDate(m.get("startDate"));
                    LocalDate e = parseDate(m.get("endDate"));
                    if (s != null) {
                        list.add(new DateRange(s, e != null && !e.isBefore(s) ? e : s));
                    }
                }
            } catch (Exception ignored) {
                // Fall back to single start/end fields below
            }
        }
        if (list.isEmpty() && fallbackStart != null) {
            LocalDate effEnd = fallbackEnd != null && !fallbackEnd.isBefore(fallbackStart) ? fallbackEnd : fallbackStart;
            list.add(new DateRange(fallbackStart, effEnd));
        }
        return list;
    }

    public static String toJson(List<DateRange> ranges) {
        if (ranges == null || ranges.isEmpty()) return null;
        try {
            List<Map<String, String>> rows = ranges.stream()
                    .filter(r -> r != null && r.startDate() != null)
                    .map(r -> {
                        Map<String, String> m = new LinkedHashMap<>();
                        m.put("startDate", r.startDate().toString());
                        m.put("endDate", r.effectiveEnd().toString());
                        return m;
                    })
                    .toList();
            return rows.isEmpty() ? null : MAPPER.writeValueAsString(rows);
        } catch (Exception ex) {
            return null;
        }
    }

    public static List<Map<String, String>> toMapList(List<DateRange> ranges) {
        if (ranges == null || ranges.isEmpty()) return List.of();
        return ranges.stream()
                .filter(r -> r != null && r.startDate() != null)
                .map(r -> Map.of(
                        "startDate", r.startDate().toString(),
                        "endDate", r.effectiveEnd().toString()
                ))
                .toList();
    }

    public static String formatSummary(List<DateRange> ranges) {
        if (ranges == null || ranges.isEmpty()) return "";
        return ranges.stream()
                .filter(r -> r != null && r.startDate() != null)
                .map(r -> {
                    LocalDate eff = r.effectiveEnd();
                    return eff.equals(r.startDate()) ? r.startDate().toString() : r.startDate() + " → " + eff;
                })
                .collect(java.util.stream.Collectors.joining(", "));
    }

    public static boolean rangesOverlap(DateRange a, DateRange b) {
        if (a == null || b == null || a.startDate() == null || b.startDate() == null) return false;
        return !a.effectiveEnd().isBefore(b.startDate()) && !b.effectiveEnd().isBefore(a.startDate());
    }

    public static LocalDate minStart(List<DateRange> ranges, LocalDate fallback) {
        return ranges.stream().map(DateRange::startDate).filter(Objects::nonNull).min(LocalDate::compareTo).orElse(fallback);
    }

    public static LocalDate maxEnd(List<DateRange> ranges, LocalDate fallback) {
        return ranges.stream().map(DateRange::effectiveEnd).filter(Objects::nonNull).max(LocalDate::compareTo).orElse(fallback);
    }

    private static LocalDate parseDate(Object raw) {
        if (raw == null) return null;
        String s = String.valueOf(raw).trim();
        if (s.isBlank()) return null;
        try {
            return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
        } catch (Exception ex) {
            return null;
        }
    }
}
