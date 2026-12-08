package com.unor.unowhere.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small shared helpers that turn raw numbers into text a person can read. */
public final class Formatting {

    private static final DateTimeFormatter CLOCK =
            DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private Formatting() {
    }

    /** "85 m" for short walks, "1.20 km" from 1,000 m. Two decimals are kept below 10 m. */
    public static String distance(double meters) {
        if (meters < 0 || Double.isNaN(meters)) {
            return "-";
        }
        if (meters < 1000) {
            return Math.round(meters) + " m";
        }
        return String.format(Locale.ENGLISH, "%.2f km", meters / 1000.0);
    }

    /** Exact distance with two decimals, as measured in the data set: "122.64 m". */
    public static String preciseDistance(double meters) {
        if (meters < 0 || Double.isNaN(meters)) {
            return "-";
        }
        return String.format(Locale.ENGLISH, "%.2f m", meters);
    }

    /** "under a minute", "4 min", "1 h 5 min". */
    public static String duration(double seconds) {
        if (seconds < 0 || Double.isNaN(seconds)) {
            return "-";
        }
        long totalMinutes = Math.round(seconds / 60.0);
        if (totalMinutes < 1) {
            return "under a minute";
        }
        if (totalMinutes < 60) {
            return totalMinutes + " min";
        }
        long hours = totalMinutes / 60;
        long minutes = totalMinutes % 60;
        return minutes == 0 ? hours + " h" : hours + " h " + minutes + " min";
    }

    /** Clock time of arrival if the user leaves at the given time, e.g. "10:24 AM". */
    public static String arrivalTime(LocalTime departure, double etaSeconds) {
        if (departure == null || etaSeconds < 0 || Double.isNaN(etaSeconds)) {
            return "-";
        }
        return departure.plusSeconds(Math.round(etaSeconds)).format(CLOCK);
    }
}
