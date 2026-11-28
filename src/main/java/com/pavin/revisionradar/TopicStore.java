package com.pavin.revisionradar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Keeps topics in a tab-separated text file so the data stays human readable and easy to back up. */
public final class TopicStore {

    private static final String HEADER = "id\tsubject\tname\trepetitions\tease\tintervalDays\tdue\tlastReviewed\tlapses";

    private final Path file;
    private final List<Topic> topics = new ArrayList<>();

    public TopicStore(Path file) throws IOException {
        this.file = file;
        load();
    }

    private void load() throws IOException {
        if (!Files.exists(file)) {
            return;
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String[] f = line.split("\t", -1);
            if (f.length != 9) {
                throw new IOException("Corrupt data on line " + (i + 1) + " of " + file);
            }
            topics.add(new Topic(Integer.parseInt(f[0]), f[1], f[2], Integer.parseInt(f[3]),
                    Double.parseDouble(f[4]), Integer.parseInt(f[5]), LocalDate.parse(f[6]),
                    f[7].isEmpty() ? null : LocalDate.parse(f[7]), Integer.parseInt(f[8])));
        }
    }

    public void save() throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Topic t : topics) {
            lines.add(String.join("\t", String.valueOf(t.id()), clean(t.subject()), clean(t.name()),
                    String.valueOf(t.repetitions()), String.valueOf(t.ease()),
                    String.valueOf(t.intervalDays()), t.due().toString(),
                    t.lastReviewed() == null ? "" : t.lastReviewed().toString(),
                    String.valueOf(t.lapses())));
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static String clean(String s) {
        return s.replace('\t', ' ').replace('\n', ' ').trim();
    }

    public Topic add(String subject, String name, LocalDate today) {
        int nextId = topics.stream().mapToInt(Topic::id).max().orElse(0) + 1;
        Topic t = Topic.fresh(nextId, clean(subject), clean(name), today);
        topics.add(t);
        return t;
    }

    public Optional<Topic> find(int id) {
        return topics.stream().filter(t -> t.id() == id).findFirst();
    }

    public void replace(Topic updated) {
        for (int i = 0; i < topics.size(); i++) {
            if (topics.get(i).id() == updated.id()) {
                topics.set(i, updated);
                return;
            }
        }
        throw new IllegalArgumentException("No topic with id " + updated.id());
    }

    public List<Topic> all() {
        return List.copyOf(topics);
    }

    /** Due topics, most overdue first, then by subject so a session stays coherent. */
    public List<Topic> dueOn(LocalDate today) {
        return topics.stream()
                .filter(t -> t.isDue(today))
                .sorted(Comparator.comparing((Topic t) -> t.due())
                        .thenComparing(Topic::subject)
                        .thenComparingInt(Topic::id))
                .toList();
    }
}
