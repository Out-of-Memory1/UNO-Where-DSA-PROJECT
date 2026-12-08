package com.unor.unowhere.model;

/**
 * One numbered turn-by-turn instruction, declared as an immutable record.
 *
 * @param number step number shown to the user (1, 2, 3 ...)
 * @param instruction the walking instruction for this step
 * @param fromName building where the step starts
 * @param landmark building reached at the end of the step (landmark cue)
 * @param segmentMeters length of this step
 * @param cumulativeMeters distance walked so far, including this step
 */
public record RouteStep(int number, String instruction, String fromName, String landmark,
        double segmentMeters, double cumulativeMeters) {

    public RouteStep {
        instruction = instruction == null ? "" : instruction;
        fromName = fromName == null ? "" : fromName;
        landmark = landmark == null ? "" : landmark;
        segmentMeters = Math.max(0, segmentMeters);
        cumulativeMeters = Math.max(0, cumulativeMeters);
    }

    @Override
    public String toString() {
        return number + ". " + instruction;
    }
}
