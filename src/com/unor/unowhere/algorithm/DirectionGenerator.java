package com.unor.unowhere.algorithm;

import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.Edge;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RouteStep;
import com.unor.unowhere.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the ordered stops produced by the stack-based reconstruction into
 * sequential, turn-by-turn text instructions with landmark cues (Objective 4).
 *
 * Each walkway carries its own surveyed instruction for both directions of
 * travel. For every segment the generator picks the instruction that matches
 * the direction actually walked (Edge.directionFrom) and names the building
 * reached at the end of the step as the landmark.
 *
 * Complexity: O(P) for a route of P stops.
 */
public final class DirectionGenerator {

    private DirectionGenerator() {
    }

    public static List<RouteStep> generate(Route route) {
        if (route == null) {
            throw new IllegalArgumentException("Cannot write directions for a null route");
        }
        List<RouteStep> steps = new ArrayList<>();
        if (route.isTrivial()) {
            String name = route.getStart().name();
            steps.add(new RouteStep(1, "You are already at " + name + ".", name, name, 0, 0));
            return steps;
        }

        List<Building> stops = route.getStops();
        List<Edge> segments = route.getSegments();
        double cumulative = 0;
        for (int i = 0; i < segments.size(); i++) {
            Building from = stops.get(i);
            Building to = stops.get(i + 1);
            Edge segment = segments.get(i);
            cumulative += segment.distanceMeters();

            String surveyed = segment.directionFrom(from.id());
            StringBuilder sentence = new StringBuilder();
            sentence.append("From ").append(from.name()).append(" to ").append(to.name())
                    .append(" (").append(Formatting.preciseDistance(segment.distanceMeters())).append("): ");
            if (surveyed.isEmpty()) {
                sentence.append("Walk to ").append(to.name()).append('.');
            } else {
                sentence.append(surveyed);
            }
            steps.add(new RouteStep(i + 1, sentence.toString(), from.name(), to.name(),
                    segment.distanceMeters(), cumulative));
        }
        String destination = route.getDestination().name();
        steps.add(new RouteStep(segments.size() + 1, "You have arrived at " + destination + ".",
                destination, destination, 0, cumulative));
        return steps;
    }
}
