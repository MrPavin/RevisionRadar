package com.pavin.revisionradar;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** Command line entry point. Run without arguments for help. */
public final class Main {

    private static final String HELP = """
            RevisionRadar - a spaced-repetition planner for exam topics

            Usage: revisionradar <command> [arguments]

              add <subject> <topic...>   add a topic (subject is one word, use _ for spaces)
              list [subject]             show every topic with its next due date
              due                        show what you should revise today
              rate <id> <0-5>            record how well you recalled a topic
              review                     interactive session over everything due today
              forecast [days]            bar chart of reviews coming up (default 14 days)
              stats                      progress per subject

            Environment:
              REVISIONRADAR_FILE   data file (default ~/.revisionradar/topics.tsv)
              REVISIONRADAR_TODAY  pretend today is this date, yyyy-mm-dd (handy for demos)
            """;

    private Main() { }

    public static void main(String[] args) {
        try {
            System.exit(run(args));
        } catch (IOException e) {
            System.err.println("Could not read or write the data file: " + e.getMessage());
            System.exit(2);
        }
    }

    static int run(String[] args) throws IOException {
        if (args.length == 0 || args[0].equals("help")) {
            System.out.print(HELP);
            return 0;
        }
        LocalDate today = System.getenv("REVISIONRADAR_TODAY") != null
                ? LocalDate.parse(System.getenv("REVISIONRADAR_TODAY")) : LocalDate.now();
        String file = System.getenv("REVISIONRADAR_FILE") != null ? System.getenv("REVISIONRADAR_FILE")
                : System.getProperty("user.home") + "/.revisionradar/topics.tsv";
        TopicStore store = new TopicStore(Path.of(file));

        switch (args[0]) {
            case "add" -> {
                if (args.length < 3) {
                    return usage("add <subject> <topic...>");
                }
                String subject = args[1].replace('_', ' ');
                String name = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                Topic t = store.add(subject, name, today);
                store.save();
                System.out.printf("Added #%d [%s] %s%n", t.id(), t.subject(), t.name());
            }
            case "list" -> {
                String filter = args.length > 1 ? args[1].replace('_', ' ') : null;
                store.all().stream()
                        .filter(t -> filter == null || t.subject().equalsIgnoreCase(filter))
                        .forEach(t -> System.out.printf("#%-3d %-20s %-34s due %s%s%n", t.id(), t.subject(),
                                t.name(), t.due(), t.isDue(today) ? "  <- due" : ""));
            }
            case "due" -> printDue(store.dueOn(today), today);
            case "rate" -> {
                if (args.length != 3) {
                    return usage("rate <id> <0-5>");
                }
                int id = Integer.parseInt(args[1]);
                int grade = Integer.parseInt(args[2]);
                Topic t = store.find(id).orElse(null);
                if (t == null) {
                    System.err.println("No topic with id " + id);
                    return 1;
                }
                Topic next = Sm2Scheduler.review(t, grade, today);
                store.replace(next);
                store.save();
                System.out.printf("#%d next review %s (in %d day%s, ease %.2f)%n", id, next.due(),
                        next.intervalDays(), next.intervalDays() == 1 ? "" : "s", next.ease());
            }
            case "review" -> interactiveReview(store, today);
            case "forecast" -> {
                int days = args.length > 1 ? Integer.parseInt(args[1]) : 14;
                System.out.print(Report.forecastChart(Report.forecast(store.all(), today, days)));
            }
            case "stats" -> System.out.print(Report.statsTable(Report.subjectStats(store.all(), today)));
            default -> {
                System.err.println("Unknown command: " + args[0]);
                System.out.print(HELP);
                return 1;
            }
        }
        return 0;
    }

    private static int usage(String text) {
        System.err.println("Usage: revisionradar " + text);
        return 1;
    }

    private static void printDue(List<Topic> due, LocalDate today) {
        if (due.isEmpty()) {
            System.out.println("Nothing due today. Enjoy the break.");
            return;
        }
        System.out.printf("%d topic%s due:%n", due.size(), due.size() == 1 ? "" : "s");
        for (Topic t : due) {
            long late = t.daysOverdue(today);
            System.out.printf("  #%-3d [%s] %s%s%n", t.id(), t.subject(), t.name(),
                    late > 0 ? " (" + late + " day" + (late == 1 ? "" : "s") + " overdue)" : "");
        }
    }

    private static void interactiveReview(TopicStore store, LocalDate today) throws IOException {
        List<Topic> due = store.dueOn(today);
        if (due.isEmpty()) {
            System.out.println("Nothing due today.");
            return;
        }
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        int done = 0;
        for (Topic t : due) {
            System.out.printf("%n(%d/%d) [%s] %s%nRecall it, then grade yourself 0-5 (q to stop): ",
                    done + 1, due.size(), t.subject(), t.name());
            String line = in.readLine();
            if (line == null || line.trim().equalsIgnoreCase("q")) {
                break;
            }
            try {
                Topic next = Sm2Scheduler.review(t, Integer.parseInt(line.trim()), today);
                store.replace(next);
                store.save();
                done++;
                System.out.println("  see you again on " + next.due());
            } catch (IllegalArgumentException e) {
                System.out.println("  please enter a whole number from 0 to 5");
            }
        }
        System.out.printf("%nSession finished: %d of %d reviewed.%n", done, due.size());
    }
}
