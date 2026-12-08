package com.unor.unowhere.config;

/**
 * Every tunable value in UNO-Where lives here (Non-Functional Requirement
 * NFR-04, Maintainability). Changing walking speed, file names or limits never
 * requires editing any other class.
 */
public final class AppConfig {

    private AppConfig() {
    }

    // ---------------------------------------------------------------- branding
    public static final String APP_NAME = "UNO-Where";
    public static final String APP_TAGLINE = "UNO-R Campus Navigator";
    public static final String CAMPUS_NAME = "University of Negros Occidental - Recoletos";
    public static final String CAMPUS_CITY = "Bacolod City, Philippines";

    // ------------------------------------------------------------ data sources
    /** Folder that holds the campus CSV files, relative to where the app is run. */
    public static final String DATA_DIRECTORY = "data";
    public static final String LOCATIONS_FILE = "locations.csv";
    public static final String PATHS_FILE = "paths.csv";
    public static final String MAP_LAYOUT_FILE = "map_layout.csv";

    // ------------------------------------------------------------ travel maths
    /**
     * Standard pedestrian walking speed in metres per second used by the
     * offline Estimated Time of Arrival (Objective 5). 1.30 m/s is about 4.7 km/h.
     */
    public static final double WALKING_SPEED_MPS = 1.30;

    // ------------------------------------------------------- route preferences
    /**
     * Covered Walkway preference: when no fully covered route exists, each metre
     * of an uncovered walkway costs this many metres in the relaxed search, so
     * the route with the least exposed walking wins. 5.0 accepts up to 4 extra
     * covered metres to avoid 1 uncovered metre. Must be 1.0 or more.
     */
    public static final double UNCOVERED_PENALTY_MULTIPLIER = 5.0;

    // ------------------------------------------------------------------ search
    /** Maximum autocomplete suggestions shown under a search field. */
    public static final int MAX_SUGGESTIONS = 8;

    /** Maximum number of recent route searches kept on the history stack. */
    public static final int MAX_HISTORY = 10;

    /**
     * Building codes shown as one-tap "Suggested campus picks" on the Routes
     * screen. Codes that do not exist in locations.csv are simply skipped.
     */
    public static final String[] QUICK_PICK_CODES = {"108", "131", "104", "120"};

    // ------------------------------------------------------- data sanity rules
    /** Walkway distances outside this range are rejected as data-entry mistakes. */
    public static final double MIN_PATH_METERS = 0.5;
    public static final double MAX_PATH_METERS = 5000.0;

    // -------------------------------------------------------------- interface
    /** Phone-sized portrait window, matching the GUI requirement mock-ups. */
    public static final int WINDOW_WIDTH = 400;
    public static final int WINDOW_HEIGHT = 820;
}
