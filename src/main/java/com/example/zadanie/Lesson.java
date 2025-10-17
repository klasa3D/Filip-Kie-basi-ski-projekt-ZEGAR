package com.example.zadanie;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;

public class Lesson {
    private String day;
    private String subject;
    private String time;
    private String room;
    private String className;
    private LocalTime start;
    private LocalTime end;
    private int lessonNumber;

    public Lesson(String day, String subject, String time, String room, String className, int lessonNumber) {
        this.day = day;
        this.subject = subject;
        this.time = time;
        this.room = room;
        this.className = className;
        this.lessonNumber = lessonNumber;

        try {
            if (time != null && time.contains("-")) {
                String[] parts = time.split("-");
                this.start = LocalTime.parse(parts[0]);
                this.end = LocalTime.parse(parts[1]);
            } else {
                this.start = null;
                this.end = null;
            }
        } catch (Exception e) {
            this.start = null;
            this.end = null;
        }
    }

    public String getDay() { return day; }
    public String getSubject() { return subject; }
    public String getTime() { return time; }
    public String getRoom() { return room; }
    public String getClassName() { return className; }
    public LocalTime getStartTime() { return start; }
    public LocalTime getEndTime() { return end; }
    public int getLessonNumber() { return lessonNumber; }

    public StringProperty dayProperty() { return new SimpleStringProperty(day); }
    public StringProperty subjectProperty() { return new SimpleStringProperty(subject); }
    public StringProperty timeProperty() { return new SimpleStringProperty(time); }
    public StringProperty roomProperty() { return new SimpleStringProperty(room); }
    public StringProperty classNameProperty() { return new SimpleStringProperty(className); }
    public StringProperty lessonNumberProperty() { return new SimpleStringProperty(String.valueOf(lessonNumber)); }

    public boolean dayMatches(DayOfWeek d) {
        return day.equalsIgnoreCase(d.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pl-PL")));
    }

    public boolean isNow(LocalTime now) {
        LocalTime start = getStartTime();
        LocalTime end = getEndTime();
        if (start == null || end == null || now == null) return false;
        return !now.isBefore(start) && !now.isAfter(end);
    }
}