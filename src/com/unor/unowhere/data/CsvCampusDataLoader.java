package com.unor.unowhere.data;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.MapShape;
import com.unor.unowhere.structures.CampusGraph;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * FILE HANDLING MODULE: reads the campus from plain CSV files
 * (Functional Requirement FR-01, Map Initialization).
 *
 * locations.csv building_code, building_name, x, y, position_source
 * paths.csv source_building, target_building, distance_meters,
 * direction, reverse_direction, has_stairs, is_covered
 * map_layout.csv kind, shape, coords (optional, drawing only)
 *
 * Lines that are blank or start with '#' are comments. Every fatal problem
 * names the file and line number; problems that do not stop routing are
 * collected as warnings.
 *
 * Complexity: O(V + E * d + S) for V buildings, E walkways (d = degree checked
 * for duplicates) and S map shapes - linear in the size of the files.
 */
public class CsvCampusDataLoader implements CampusDataLoader {

    /** source, target, distance, direction, reverse direction, has_stairs, is_covered. */
    private static final int PATH_COLUMNS = 7;

    private final File directory;
    private final List<String> warnings = new ArrayList<>();

    /** Uses the folder configured in AppConfig. */
    public CsvCampusDataLoader() {
        this(new File(AppConfig.DATA_DIRECTORY));
    }

    public CsvCampusDataLoader(File directory) {
        if (directory == null) {
            throw new IllegalArgumentException("Data directory cannot be null");
        }
        this.directory = directory;
    }

    @Override
    public CampusDataSet load() {
        warnings.clear();
        CampusGraph graph = new CampusGraph();
        loadLocations(graph, new File(directory, AppConfig.LOCATIONS_FILE));
        loadPaths(graph, new File(directory, AppConfig.PATHS_FILE));
        List<MapShape> shapes = loadMapLayout(new File(directory, AppConfig.MAP_LAYOUT_FILE));

        if (graph.getBuildingCount() == 0) {
            throw new CampusDataException("No buildings were loaded. "
                    + AppConfig.LOCATIONS_FILE + " appears to be empty.");
        }
        if (graph.getEdgeCount() == 0) {
            throw new CampusDataException("No walkways were loaded, so no route could ever be "
                    + "calculated. Check " + AppConfig.PATHS_FILE + ".");
        }
        warnAboutIsolatedBuildings(graph);
        return new CampusDataSet(graph, shapes, warnings);
    }

    // ------------------------------------------------------------- locations
    private void loadLocations(CampusGraph graph, File file) {
        for (String[] row : readCsv(file, 5, true)) {
            int line = lineOf(row);
            String code = row[0];
            String name = row[1];
            try {
                double x = parseNumber(row[2], file.getName(), line, "x");
                double y = parseNumber(row[3], file.getName(), line, "y");
                boolean estimated = parsePositionSource(row[4], file.getName(), line);
                graph.addBuilding(code, name, BuildingClassifier.classify(name), x, y,estimated);
            } catch (IllegalArgumentException problem) {
                throw new CampusDataException(file.getName(), line, problem.getMessage());
            }
        }
    }

    // ----------------------------------------------------------------- paths
    private void loadPaths(CampusGraph graph, File file) {
        for (String[] row : readCsv(file, PATH_COLUMNS, true)) {
            int line = lineOf(row);
            int fromId = resolveBuilding(graph, row[0]);
            int toId = resolveBuilding(graph, row[1]);
            if (fromId < 0) {
                throw new CampusDataException(file.getName(), line, "unknown building '" + row[0]
                        + "'. Add it to " + AppConfig.LOCATIONS_FILE + " first.");
            }
            if (toId < 0) {
                throw new CampusDataException(file.getName(), line, "unknown building '" + row[1]
                        + "'. Add it to " + AppConfig.LOCATIONS_FILE + " first.");
            }
            if (fromId == toId) {
                warnings.add(file.getName() + " line " + line + ": walkway from '" + row[0]
                        + "' to itself was skipped.");
                continue;
            }
            double distance = parseDistance(row[2], file.getName(), line);
            if (distance < AppConfig.MIN_PATH_METERS || distance > AppConfig.MAX_PATH_METERS) {
                throw new CampusDataException(file.getName(), line, "distance " + distance
                        + " m is outside the accepted range " + AppConfig.MIN_PATH_METERS
                        + " to " + AppConfig.MAX_PATH_METERS + " m.");
            }
            if (row[3].isBlank()) {
                warnings.add(file.getName() + " line " + line + ": no direction text for "
                        + row[0] + " -> " + row[1] + "; a generic instruction will be shown.");
            }
            if (row[4].isBlank()) {
                warnings.add(file.getName() + " line " + line + ": no reverse direction text for "
                        + row[1] + " -> " + row[0] + "; a generic instruction will be shown.");
            }
            boolean hasStairs = parseFlag(row[5], file.getName(), line, "has_stairs");
            boolean isCovered = parseFlag(row[6], file.getName(), line, "is_covered");
            boolean added = graph.addEdge(fromId, toId, distance, row[3], row[4], hasStairs, isCovered);
            if (!added) {
                warnings.add(file.getName() + " line " + line + ": " + row[0] + " and " + row[1]
                        + " are already connected by a walkway that is as short and as accessible,"
                        + " so this row was ignored.");
            }
        }
    }

    /** A walkway may name a building by its name or by its building code. */
    private static int resolveBuilding(CampusGraph graph, String text) {
        int id = graph.findIdByName(text);
        return id >= 0 ? id : graph.findIdByCode(text);
    }

    // ------------------------------------------------------------ map layout
    private List<MapShape> loadMapLayout(File file) {
        List<MapShape> shapes = new ArrayList<>();
        if (!file.exists()) {
            warnings.add(AppConfig.MAP_LAYOUT_FILE + " was not found, so the map shows "
                    + "buildings and walkways only.");
            return shapes;
        }
        for (String[] row : readCsv(file, 3, false)) {
            int line = lineOf(row);
            String shape = row[1].trim().toUpperCase();
            List<Double> numbers = new ArrayList<>();
            for (String token : row[2].trim().split("[\\s;]+")) {
                if (!token.isEmpty()) {
                    numbers.add(parseNumber(token, file.getName(), line, "coords"));
                }
            }
            boolean box = shape.equals("RECT") || shape.equals("OVAL");
            boolean path = shape.equals("POLYGON") || shape.equals("POLYLINE");
            if (box && numbers.size() != 4) {
                throw new CampusDataException(file.getName(), line,
                        shape + " needs exactly 4 numbers: x y width height.");
            }
            if (path && (numbers.size() < 4 || numbers.size() % 2 != 0)) {
                throw new CampusDataException(file.getName(), line,
                        shape + " needs at least two x y points.");
            }
            if (!box && !path) {
                throw new CampusDataException(file.getName(), line, "unknown shape '" + row[1]
                        + "'. Use POLYGON, POLYLINE, RECT or OVAL.");
            }
            shapes.add(new MapShape(row[0], shape, numbers));
        }
        return shapes;
    }

    /** A building with no walkway can never be reached; that is almost always a missing row. */
    private void warnAboutIsolatedBuildings(CampusGraph graph) {
        for (Building building : graph.getAllBuildings()) {
            if (graph.getNeighbors(building.id()).isEmpty()) {
                warnings.add("'" + building.name() + "' (" + building.code()
                        + ") has no walkways, so no route can reach it.");
            }
        }
    }

    // ------------------------------------------------------------ CSV engine
    /**
     * Reads a CSV file and returns its data rows. Each row has exactly
     * expectedColumns cells plus one extra cell holding the source line
     * number, which is what makes the line-numbered error messages possible.
     */
    private List<String[]> readCsv(File file, int expectedColumns, boolean required) {
        if (!file.exists()) {
            throw new CampusDataException("Cannot find " + file.getPath()
                    + ". Run the application from the project folder so the '"
                    + AppConfig.DATA_DIRECTORY + "' folder is visible.");
        }
        List<String[]> rows = new ArrayList<>();
        int lineNumber = 0;
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(),StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1); // byte-order mark written by Excel
                }
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] cells = splitCsvLine(line);
                if (cells.length != expectedColumns) {
                    String hint = file.getName().equals(AppConfig.PATHS_FILE) && cells.length == 5
                            ? " The has_stairs and is_covered columns (true or false) are required."
                            : " If a value contains a comma, wrap it in double quotes.";
                    throw new CampusDataException(file.getName(), lineNumber, "expected "
                            + expectedColumns + " columns but found " + cells.length + "." + hint);
                }
                String[] withLine = new String[expectedColumns + 1];
                System.arraycopy(cells, 0, withLine, 0, expectedColumns);
                withLine[expectedColumns] = String.valueOf(lineNumber);
                rows.add(withLine);
            }
        } catch (IOException failure) {
            throw new CampusDataException("Could not read " + file.getPath() + ": "
                    + failure.getMessage(), failure);
        }
        if (required && rows.isEmpty()) {
            throw new CampusDataException(file.getName() + " contains no data rows.");
        }
        return rows;
    }

    /** Minimal CSV splitter that understands double-quoted fields containing commas. */
    static String[] splitCsvLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);
            if (insideQuotes) {
                if (character == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        insideQuotes = false;
                    }
                } else {
                    current.append(character);
                }
            } else if (character == '"') {
                insideQuotes = true;
            } else if (character == ',') {
                cells.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(character);
            }
        }
        cells.add(current.toString().trim());
        return cells.toArray(new String[0]);
    }

    private static int lineOf(String[] row) {
        return Integer.parseInt(row[row.length - 1]);
    }

    /** Accepts "39.21" and also "39.21 m", the format of the original survey sheet. */
    private static double parseDistance(String raw, String fileName, int line) {
        String cleaned = raw.trim();
        if (cleaned.toLowerCase().endsWith("m")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        return parseNumber(cleaned, fileName, line, "distance_meters");
    }

    private static double parseNumber(String raw, String fileName, int line, String column) {
        try {
            double value = Double.parseDouble(raw.trim());
            if (!Double.isFinite(value)) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException problem) {
            throw new CampusDataException(fileName, line,
                    "column '" + column + "' must be a number but contains '" + raw + "'.");
        }
    }

    /**
     * Reads a has_stairs or is_covered cell. Accepts true/false, yes/no, y/n
     * and 1/0 in any letter case; anything else, including an empty cell, is
     * rejected, because guessing "no stairs" would be unsafe for a wheelchair
     * user.
     */
    static boolean parseFlag(String raw, String fileName, int line, String column) {
        String value = raw == null ? "" : raw.trim().toLowerCase();
        switch (value) {
            case "true":
            case "yes":
            case "y":
            case "1":
                return true;
            case "false":
            case "no":
            case "n":
            case "0":
                return false;
            default:
                throw new CampusDataException(fileName, line, "column '" + column
                        + "' must be true or false but contains '" + raw + "'.");
        }
    }

    private static boolean parsePositionSource(String raw, String fileName, int line) {
        String value = raw.trim().toUpperCase();
        if (value.isEmpty() || value.equals("LABELLED")) {
            return false;
        }
        if (value.equals("ESTIMATED")) {
            return true;
        }
        throw new CampusDataException(fileName, line,
                "position_source must be LABELLED or ESTIMATED but contains '" + raw + "'.");
    }
}
