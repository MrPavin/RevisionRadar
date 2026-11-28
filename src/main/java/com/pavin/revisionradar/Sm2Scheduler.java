package com.pavin.revisionradar;

import java.time.LocalDate;

/**
 * Spaced-repetition scheduler based on the SM-2 algorithm.
 *
 * Grades run from 0 (complete blank) to 5 (perfect recall). A grade below 3 counts as a lapse and
 * restarts the topic; a grade of 3 or more stretches the interval between reviews.
 */
public final class Sm2Scheduler {

    public static final double MIN_EASE = 1.3;
    public static final int PASS_MARK = 3;

    private Sm2Scheduler() { }

    public static Topic review(Topic topic, int grade, LocalDate today) {
        if (grade < 0 || grade > 5) {
            throw new IllegalArgumentException("Grade must be between 0 and 5, got " + grade);
        }
        if (grade < PASS_MARK) {
            double ease = Math.max(MIN_EASE, topic.ease() - 0.2);
            int lapses = topic.repetitions() > 0 ? topic.lapses() + 1 : topic.lapses();
            return new Topic(topic.id(), topic.subject(), topic.name(), 0, ease, 1,
                    today.plusDays(1), today, lapses);
        }

        int repetitions = topic.repetitions() + 1;
        int interval;
        if (repetitions == 1) {
            interval = 1;
        } else if (repetitions == 2) {
            interval = 6;
        } else {
            interval = (int) Math.round(topic.intervalDays() * topic.ease());
        }
        int miss = 5 - grade;
        double ease = Math.max(MIN_EASE, topic.ease() + (0.1 - miss * (0.08 + miss * 0.02)));
        return new Topic(topic.id(), topic.subject(), topic.name(), repetitions, ease, interval,
                today.plusDays(interval), today, topic.lapses());
    }
}
