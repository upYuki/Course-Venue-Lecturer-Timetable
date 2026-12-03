# Project notes

## Purpose
Manage course, venue, lecturer and lecture-time information using a Babcock-style weekday timetable.

## Main class
`Main.java` contains the Swing interface, local CSV persistence, basic clash checks and Excel export. This keeps the student project short and easy to explain.

## Data record
Each timetable record contains:
1. Day
2. Time
3. Venue
4. Class / Level
5. Course code, course title, student group and lecturer details

## Limitations
- The system is a manual timetable manager, not an automatic scheduler.
- The lecturer name is assumed to be the last line of the lecture-details text.
- Conflict checking only compares entries with exactly the same day and time label.
- It does not check venue capacity, student-group conflicts, lecturer availability outside the entered timetable, or overlapping time ranges.
