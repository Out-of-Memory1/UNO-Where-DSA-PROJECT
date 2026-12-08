package com.unor.unowhere.algorithm;

import com.unor.unowhere.config.AppConfig;

/**
 * OFFLINE ESTIMATED TIME OF ARRIVAL (Objective 5).
 *
 * No GPS, no server: the total route distance divided by the standard
 * pedestrian walking speed configured in AppConfig.
 *
 * ETA (seconds) = distance (m) / walking speed (m/s)
 *
 * Complexity: O(1) time and space.
 */
public final class TravelTimeEstimator {

    private TravelTimeEstimator() {
    }

    public static double estimateSeconds(double distanceMeters) {
        if (distanceMeters < 0 || Double.isNaN(distanceMeters)) {
            throw new IllegalArgumentException("Distance cannot be negative");
        }
        double speed = AppConfig.WALKING_SPEED_MPS;
        if (speed <= 0) {
            throw new IllegalStateException("AppConfig.WALKING_SPEED_MPS must be greater than zero");
        }
        return distanceMeters / speed;
    }
}
