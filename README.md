# Course-Venue-Lecturer Timetable System

A simple Java Swing desktop application based on the structure of the supplied Babcock University School of Computing 2026/2027 First Semester timetable.

## Features
- View the timetable entries in a searchable table.
- Add, edit and delete lecture entries.
- Detect same-time venue clashes.
- Detect same-time lecturer clashes (uses the final line of the lecture details as the lecturer name).
- Export all entries to an Excel `.xlsx` file.
- Stores changes locally in `data/timetable.csv`.

## Requirements
- JDK 17 or newer
- Maven 3.8 or newer
- Internet access on the first Maven build so Maven can download Apache POI

## Run
Open a terminal in this project folder and run:

```bash
mvn clean compile exec:java
```

## How to enter a lecture
Put the information in the details box on separate lines, following the source timetable format:

```text
COS201
Computer Programming I
CS - Group A
Lecturer Name
```

The last line is used as the lecturer name for the simple lecturer-clash check.

## Excel export
Click **Export to Excel**, choose a location and save. The exported workbook contains a `Timetable` sheet with Day, Time, Venue, Level and Course / Lecturer details columns.

## Data source and scope
The initial records were extracted from the five weekday sheets (Monday to Friday) in the supplied workbook:
`School of Computing 20262027 First Semester Teaching Timetable v0.31.xlsx`.

The supplied timetable includes some cells with incomplete or irregular text, and some entries such as BIS / Chapel Seminar. These are retained as displayed rather than silently rewritten. The application is a simple timetable manager, not an automatic timetable-generation engine. It does not independently verify lecturer availability, student-group conflicts, venue capacity or academic rules.

## GitHub
Create a repository named `Course-Venue-Lecturer-Timetable`, then from this folder run:

```bash
git init
git add .
git commit -m "Initial timetable system"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/Course-Venue-Lecturer-Timetable.git
git push -u origin main
```

Replace `YOUR-USERNAME` with your GitHub username.
