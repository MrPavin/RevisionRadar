package com.pavin.revisionradar;

import java.time.LocalDate;

/**
 * One syllabus topic being revised. Immutable: every review produces a new Topic.
 *
 * @param id           stable numeric id used by the command line
 * @param subject      course or subject name, for example "Cyber Law"
 * @param name         the topic itself
 * @param repetitions  consecutive successful reviews
 * @param ease         ease factor; higher means the interval grows faster
 * @param intervalDays days until the next review after the last successful one
 * @param due          date the topic is next due
 * @param lastReviewed date of the last review, or null if never reviewed
 * @param lapses       how many times the topic was forgotten after being learned
 */
public record Topic(int id, String subject, String name, int repetitions, double ease,
                    int intervalDays, LocalDate due, LocalDate lastReviewed, int lapses) {

    public static final double DEFAULT_EASE = 2.5;

    /** A brand new topic is due immediately. */
    public static Topic fresh(int id, String subject, String name, LocalDate today) {
        return new Topic(id, subject, name, 0, DEFAULT_EASE, 0, today, null, 0);
    }

    public boolean isDue(LocalDate today) {
        return !due.isAfter(today);
    }

    public long daysOverdue(LocalDate today) {
        return Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(due, today));
    }

    /** A topic counts as mastered once its review gap has stretched to three weeks. */
    public boolean isMastered() {
        return intervalDays >= 21;
    }
}
