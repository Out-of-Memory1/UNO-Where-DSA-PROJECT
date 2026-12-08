package com.unor.unowhere.model;

/**
 * Category of a campus building. The category is not typed into the data
 * file; BuildingClassifier derives it from the building name.
 */
public enum BuildingType {

    GATE("Gate"),
    ACADEMIC("Academic Building"),
    ADMINISTRATIVE("Office"),
    RELIGIOUS("Chapel and Religious Facility"),
    SPORTS("Sports Facility"),
    EVENT_VENUE("Event Venue"),
    OPEN_SPACE("Park and Open Space"),
    SERVICE("Student Service");

    private final String label;

    BuildingType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
