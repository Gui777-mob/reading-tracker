package br.edu.unifalmg.readingtracker.domain;

import java.util.List;
import java.util.Set;

/**
 * Controlled values defined in Section 4 of the Reading Tracker specification (US English).
 */
public final class ControlledValues {

    private ControlledValues() {
    }

    public static final String STATUS_WANT_TO_READ = "Want to read";
    public static final String STATUS_READING = "Reading";
    public static final String STATUS_PAUSED = "Paused";
    public static final String STATUS_READ = "Read";
    public static final String STATUS_ABANDONED = "Abandoned";

    public static final List<String> FORMS = List.of(
            "Novel",
            "Novella",
            "Short Story",
            "Short Story Collection",
            "Play",
            "Essay",
            "Treatise",
            "Diary",
            "Graphic Novel"
    );

    public static final List<String> MODES = List.of(
            "Prose",
            "Drama",
            "Poetry",
            "Sequential Art"
    );

    public static final List<String> CONTENTS = List.of(
            "Fiction",
            "Non-fiction"
    );

    public static final List<String> STATUSES = List.of(
            STATUS_WANT_TO_READ,
            STATUS_READING,
            STATUS_PAUSED,
            STATUS_READ,
            STATUS_ABANDONED
    );

    public static final List<String> PRIORITIES = List.of(
            "Low",
            "Medium",
            "High"
    );

    public static final Set<String> STATUSES_ALLOWING_YEAR_AND_GRADE = Set.of(
            STATUS_READ,
            STATUS_ABANDONED
    );

    public static final double GRADE_MIN = 0.0;
    public static final double GRADE_MAX = 10.0;
    public static final double GRADE_STEP = 0.5;
}
