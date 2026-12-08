package com.unor.unowhere.data;

import com.unor.unowhere.model.BuildingType;

/**
 * Derives a building's category automatically from its name, so the data
 * file only needs the code and the name.
 *
 * The rules are checked from top to bottom and the first match wins; the
 * order matters because some names contain more than one keyword (for
 * example "Sports Office" is an office, and "Green Heart Heritage Park" is a
 * park). A name that matches no rule is treated as an academic building,
 * because most unnamed "Hall" or "Building" entries on campus are academic.
 *
 * Complexity: O(R * L) for R rules and a name of length L; both are small.
 */
public final class BuildingClassifier {

    /** Keyword rules in priority order: keywords, then the resulting type. */
    private static final Object[][] RULES = {
        {new String[] {"gate"}, BuildingType.GATE},
        {new String[] {"office"}, BuildingType.ADMINISTRATIVE},
        {new String[] {"chapel", "oratory", "convent", "retreat house", "church"},BuildingType.RELIGIOUS},
        {new String[] {"canteen", "cafeteria", "clinic", "bookstore"}, BuildingType.SERVICE},
        {new String[] {"gym*", "court", "field", "pool", "track", "oval"},BuildingType.SPORTS},
        {new String[] {"auditorium", "amphitheatre", "amphitheater"},BuildingType.EVENT_VENUE},
        {new String[] {"park", "garden", "plaza"}, BuildingType.OPEN_SPACE},
        {new String[] {"hall", "building", "laborator*", "library", "school"},BuildingType.ACADEMIC},
    };

    private BuildingClassifier() {
    }

    public static BuildingType classify(String buildingName) {
        if (buildingName == null || buildingName.isBlank()) {
            throw new IllegalArgumentException("Cannot classify a building without a name");
        }
        String name = buildingName.toLowerCase();
        for (Object[] rule : RULES) {
            for (String keyword : (String[]) rule[0]) {
                if (containsWord(name, keyword)) {
                    return (BuildingType) rule[1];
                }
            }
        }
        return BuildingType.ACADEMIC;
    }

    /**
     * True when the keyword appears as a whole word. A keyword ending in "*"
     * only needs to start a word, so "gym*" matches both "Mini Gym" and
     * "Gymnasium", while "park" does not match "parking".
     */
    private static boolean containsWord(String name, String keyword) {
        boolean prefixOnly = keyword.endsWith("*");
        String word = prefixOnly ? keyword.substring(0, keyword.length() - 1) : keyword;
        int from = 0;
        while (true) {
            int index = name.indexOf(word, from);
            if (index < 0) {
                return false;
            }
            int end = index + word.length();
            boolean startsWord = index == 0 || !Character.isLetter(name.charAt(index - 1));
            boolean endsWord = end == name.length() || !Character.isLetter(name.charAt(end));
            if (startsWord && (prefixOnly || endsWord)) {
                return true;
            }
            from = index + 1;
        }
    }
}
