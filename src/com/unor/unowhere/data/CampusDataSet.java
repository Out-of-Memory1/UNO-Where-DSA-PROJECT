package com.unor.unowhere.data;

import com.unor.unowhere.model.MapShape;
import com.unor.unowhere.structures.CampusGraph;

import java.util.List;

/**
 * Everything the file-handling module produces at start-up, as an immutable
 * record: the campus graph, the background shapes of the map and any
 * non-fatal warnings found while loading.
 */
public record CampusDataSet(CampusGraph graph, List<MapShape> mapShapes, List<String> warnings) {

    public CampusDataSet {
        if (graph == null) {
            throw new IllegalArgumentException("A data set must contain a graph");
        }
        mapShapes = mapShapes == null ? List.of() : List.copyOf(mapShapes);
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
