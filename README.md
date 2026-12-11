# UNO-Where (building-to-building edition)

Offline campus navigation for the University of Negros Occidental - Recoletos.
It finds the best walking route between two campus buildings with a
multi-criteria Dijkstra's algorithm and an indexed binary min-heap, under one
of four route preferences chosen with two switches on the Routes screen:

| Avoid Stairs | Covered Walkway | Route returned |
| --- | --- | --- |
| off | off | Shortest route |
| on | off | Shortest route that uses no walkway with stairs; if none exists, the app says so |
| off | on | Shortest fully covered route; if none exists, the least exposed route (each uncovered metre costs 5x) |
| on | on | Both rules together |

It then shows the exact distance, how much of it is covered, whether it has
stairs, an estimated walking time and turn-by-turn directions.

Data set: 31 buildings and 32 walkways (30 original walkways and 2 alternate
walkways added by the group). The distances were measured with the Google Maps
Measure distance tool, not on the ground. The `has_stairs` and `is_covered` values
were recorded by the group from first-hand knowledge of the campus (8 walkways have
stairs, 22 are covered); see the comments at the top of `data/paths.csv`.

## Requirements
* JDK 17 or newer (records are used). No other software and no external libraries.

## Run
| Task | Windows | macOS / Linux |
| --- | --- | --- |
| Graphical app | `run.bat` | `./run.sh` |
| Console app | `run.bat --console` | `./run.sh --console` |
| Automated tests | `run.bat --test` | `./run.sh --test` |
| Performance benchmarks | `run.bat --bench` | `./run.sh --bench` |

Manual compile (from this folder):

javac -encoding UTF-8 --release 17 -d build $(find src test -name "*.java")
java -cp build com.unor.unowhere.Main
java -cp build com.unor.unowhere.TestRunner
java -cp build com.unor.unowhere.PerformanceBenchmark

Always run from this folder so the `data` folder is found. On Windows, keep
the project in a folder path without spaces.

## Folders
* `src/com/unor/unowhere`: the application, organised as Model-View-Controller.
* `model`: Building, Edge, Route, RouteStep, RouteResult, RoutePreference, SearchHistoryEntry, MapShape (records where possible).
* `view`: the phone-style Swing screens, the map and the console view.
* `controller`: NavigationController, SearchIndex (Trie + HashMap), CampusDirectory, SearchHistory.
* `data`: file handling, i.e. the CSV loader, the validation and the building classifier.
* `structures`: hand-built CampusGraph (adjacency list), MinHeap, SimpleStack, Trie.
* `algorithm`: Dijkstra, Merge Sort, Binary Search, directions and ETA.
* `config`, `util`: settings and formatting.
* `test`: TestRunner (TC-01 to TC-19), `regression_baseline.csv`, PerformanceBenchmark (B1 to B5) and its recorded `benchmark_results.csv`.
* `docs`: recorded test and benchmark output, screenshots and class diagrams of this version.
* `data`: `locations.csv`, `paths.csv`, `map_layout.csv`.
* `tools`: development tools that are not part of the app: ScreenshotTool (documentation screenshots), GuiWalkthroughTool (the figures of the Step-by-Step GUI documentation), GuiCheckTool (GT-08 to GT-11), DiagramTool (class-diagram sources) and generate_baseline.py (regression baseline).

## Editing the data (no Java changes needed)
* `locations.csv`: building_code, building_name, x, y, position_source.
x and y are map coordinates and are used only for drawing. `ESTIMATED` marks buildings that
are not labelled on the reference map; please verify their positions on site. On December 9, 2026,
the group plotted 11 buildings on the Locator Map; 5 positions remain ESTIMATED.
The building type is derived from the name automatically.
* `paths.csv`: source_building, target_building, distance_meters, direction, reverse_direction,
has_stairs, is_covered. The last two are required and must be `true` or `false` (yes/no and 1/0 also work).
Two buildings may have more than one walkway between them (for example stairs and a ramp);
a row is ignored only if an existing walkway is at least as short and at least as accessible.
* `map_layout.csv`: the shapes of the background map.
* After changing the data, regenerate `test/regression_baseline.csv` with `python3 tools/generate_baseline.py data/locations.csv data/paths.csv > test/regression_baseline.csv` (TC-16).
so that the regression test compares against the new distances.
* TC-14, TC-19 and TC-13 check a few distances and counts of this data set by name
(for example 8 stair walkways, Gymnasium -> Sta. Monica 687.47 m stair-free). After a ground
measurement changes the data, update those expected values together with the baseline.

## Development tools
Compile with parameter names, then run from this folder:

    javac -parameters -encoding UTF-8 --release 17 -d build $(find src test tools -name "*.java")
    java -cp build com.unor.unowhere.tools.ScreenshotTool docs/screenshots
    java -cp build com.unor.unowhere.tools.DiagramTool docs/class_diagrams
    xvfb-run java -cp build com.unor.unowhere.tools.GuiCheckTool docs/gui_checks   # GT-08 to GT-11 with simulated keyboard/mouse
    xvfb-run java -cp build com.unor.unowhere.tools.GuiWalkthroughTool docs/gui_walkthrough   # panels of GUI Figures 43, 45-55

GuiCheckTool supports, but does not replace, the manual sign-off of GT-08 to GT-11.
