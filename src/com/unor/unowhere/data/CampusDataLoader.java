package com.unor.unowhere.data;

/**
 * The seam between the application and its campus data (FR-01, NFR-04).
 *
 * Everything above this interface works with the graph only, so replacing
 * the CSV files with another source means writing one new implementation of
 * this interface and nothing else.
 */
public interface CampusDataLoader {

    /**
     * @return a fully built and validated campus data set
     * @throws CampusDataException when the data is missing or invalid
     */
    CampusDataSet load();
}
