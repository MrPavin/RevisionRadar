# RevisionRadar

A command-line **spaced-repetition planner for exam topics**, written in plain Java 17 with no external dependencies.

Instead of rereading a whole syllabus, you rate how well you recall each topic. RevisionRadar uses the SM-2 algorithm to
decide when each topic should come back: topics you know well drift further apart, topics you forget return tomorrow.

## Why this project

Most study planners are checklists. This one models forgetting. It is built around four small, testable pieces:

| File | Responsibility |
|---|---|
| `Topic.java` | Immutable record holding a topic's schedule state |
| `Sm2Scheduler.java` | The SM-2 scheduling rules (interval growth, ease factor, lapses) |
| `TopicStore.java` | Tab-separated persistence, so your data stays readable |
| `Report.java` | Workload forecast chart and per-subject progress table |
| `Main.java` | Command-line interface |

## Build and test

Requires JDK 17 or newer.

```bash
./build.sh
```

This compiles to `out/` and runs the test suite (`TestRunner`), which exits non-zero on failure.

## Usage

```bash
./radar.sh add DBMS "Normal forms"
./radar.sh add Cyber_Law "IT Act 2000 offences"
./radar.sh due                 # what to revise today
./radar.sh rate 1 4            # you recalled topic 1 well (0 = blank, 5 = perfect)
./radar.sh review              # interactive session over everything due
./radar.sh forecast 14         # bar chart of upcoming reviews
./radar.sh stats               # progress per subject
```

Sample output (after adding four topics and rating two of them):

```
$ ./radar.sh forecast 5
2026-10-01 THU | ## 2
2026-10-02 FRI | ## 2
2026-10-03 SAT |  0
2026-10-04 SUN |  0
2026-10-05 MON |  0

$ ./radar.sh stats
Subject                  Topics  Due  Mastered  Lapses  Ease
Cyber Law                     2    1         0       0  2.55
DBMS                          2    1         0       0  2.40
```

Data lives in `~/.revisionradar/topics.tsv`. Set `REVISIONRADAR_FILE` to use another file, and `REVISIONRADAR_TODAY`
(yyyy-mm-dd) to simulate a date.

## How the scheduling works

- Grade 3 to 5 counts as recalled. The first success schedules the topic for 1 day, the second for 6 days, and after that the
  interval is multiplied by the topic's ease factor.
- The ease factor rises on easy recalls and falls on hard ones, never below 1.3.
- Grade 0 to 2 counts as a lapse: the topic restarts at a 1-day interval and the lapse is counted.
- A topic whose interval reaches 21 days is shown as mastered.

## Ideas for extension

- Import a syllabus from a text file, one topic per line
- Export the forecast to CSV
- Add a JavaFX or web front end on top of `Sm2Scheduler`
