package com.pavin.revisionradar;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

/** Dependency-free tests so the project builds with nothing but a JDK. Exits non-zero on failure. */
public final class TestRunner {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 1);
    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        firstSuccessfulReviewIsOneDay();
        intervalsGrowSixThenByEase();
        lapseResetsTopic();
        easeNeverDropsBelowFloor();
        invalidGradeRejected();
        storeRoundTrip();
        forecastFoldsOverdueIntoToday();
        masteredAfterThreeWeeks();
        System.out.printf("%d passed, %d failed%n", passed, failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    static void firstSuccessfulReviewIsOneDay() {
        Topic t = Sm2Scheduler.review(Topic.fresh(1, "OS", "Deadlock", DAY), 4, DAY);
        check("first success -> 1 day", t.intervalDays() == 1 && t.due().equals(DAY.plusDays(1)));
    }

    static void intervalsGrowSixThenByEase() {
        Topic t = Topic.fresh(1, "OS", "Paging", DAY);
        t = Sm2Scheduler.review(t, 5, DAY);
        t = Sm2Scheduler.review(t, 5, DAY.plusDays(1));
        check("second success -> 6 days", t.intervalDays() == 6);
        int before = t.intervalDays();
        t = Sm2Scheduler.review(t, 5, DAY.plusDays(7));
        check("third success grows by ease", t.intervalDays() > before * 2);
    }

    static void lapseResetsTopic() {
        Topic t = Topic.fresh(1, "DBMS", "Normal forms", DAY);
        t = Sm2Scheduler.review(t, 5, DAY);
        t = Sm2Scheduler.review(t, 5, DAY.plusDays(1));
        t = Sm2Scheduler.review(t, 1, DAY.plusDays(7));
        check("lapse restarts and counts", t.repetitions() == 0 && t.intervalDays() == 1 && t.lapses() == 1);
    }

    static void easeNeverDropsBelowFloor() {
        Topic t = Topic.fresh(1, "CN", "TCP", DAY);
        for (int i = 0; i < 30; i++) {
            t = Sm2Scheduler.review(t, 0, DAY.plusDays(i));
        }
        check("ease floor 1.3", t.ease() >= Sm2Scheduler.MIN_EASE);
    }

    static void invalidGradeRejected() {
        boolean thrown = false;
        try {
            Sm2Scheduler.review(Topic.fresh(1, "A", "B", DAY), 9, DAY);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("grade 9 rejected", thrown);
    }

    static void storeRoundTrip() throws Exception {
        Path f = Files.createTempFile("radar", ".tsv");
        TopicStore s = new TopicStore(f);
        Topic a = s.add("Cyber Law", "IT Act\tSection 66", DAY);
        s.replace(Sm2Scheduler.review(a, 4, DAY));
        s.save();
        TopicStore again = new TopicStore(f);
        check("store round trip", again.all().size() == 1
                && again.find(1).get().lastReviewed().equals(DAY)
                && !again.find(1).get().name().contains("\t"));
        Files.delete(f);
    }

    static void forecastFoldsOverdueIntoToday() {
        Topic overdue = new Topic(1, "A", "x", 1, 2.5, 1, DAY.minusDays(3), DAY.minusDays(4), 0);
        Topic later = new Topic(2, "A", "y", 1, 2.5, 1, DAY.plusDays(2), DAY, 0);
        Map<LocalDate, Integer> m = Report.forecast(java.util.List.of(overdue, later), DAY, 5);
        check("overdue counted today", m.get(DAY) == 1 && m.get(DAY.plusDays(2)) == 1);
    }

    static void masteredAfterThreeWeeks() {
        Topic t = new Topic(1, "A", "x", 5, 2.6, 21, DAY.plusDays(21), DAY, 0);
        check("mastered at 21 days", t.isMastered());
    }
}
