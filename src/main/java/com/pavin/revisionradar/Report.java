package com.pavin.revisionradar;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Builds the text reports: workload forecast and per-subject progress. */
public final class Report {

    private Report() { }

    /** Counts how many reviews fall on each of the next {@code days} days; overdue work lands on day 0. */
    public static Map<LocalDate, Integer> forecast(List<Topic> topics, LocalDate today, int days) {
        Map<LocalDate, Integer> counts = new TreeMap<>();
        for (int i = 0; i < days; i++) {
            counts.put(today.plusDays(i), 0);
        }
        for (Topic t : topics) {
            LocalDate day = t.due().isBefore(today) ? today : t.due();
            if (counts.containsKey(day)) {
                counts.merge(day, 1, Integer::sum);
            }
        }
        return counts;
    }

    public static String forecastChart(Map<LocalDate, Integer> counts) {
        StringBuilder sb = new StringBuilder();
        counts.forEach((day, n) -> sb.append(String.format("%s %-3s | %s %d%n",
                day, day.getDayOfWeek().toString().substring(0, 3), "#".repeat(n), n)));
        return sb.toString();
    }

    public record SubjectStats(String subject, int topics, int due, int mastered, int lapses, double avgEase) { }

    public static List<SubjectStats> subjectStats(List<Topic> topics, LocalDate today) {
        return topics.stream()
                .collect(Collectors.groupingBy(Topic::subject, TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(e -> {
                    List<Topic> ts = e.getValue();
                    return new SubjectStats(e.getKey(), ts.size(),
                            (int) ts.stream().filter(t -> t.isDue(today)).count(),
                            (int) ts.stream().filter(Topic::isMastered).count(),
                            ts.stream().mapToInt(Topic::lapses).sum(),
                            ts.stream().mapToDouble(Topic::ease).average().orElse(0));
                })
                .toList();
    }

    public static String statsTable(List<SubjectStats> stats) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-24s %6s %4s %9s %7s %5s%n", "Subject", "Topics", "Due", "Mastered", "Lapses", "Ease"));
        for (SubjectStats s : stats) {
            sb.append(String.format("%-24s %6d %4d %9d %7d %5.2f%n",
                    s.subject(), s.topics(), s.due(), s.mastered(), s.lapses(), s.avgEase()));
        }
        return sb.toString();
    }
}
