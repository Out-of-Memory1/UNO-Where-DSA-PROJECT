# UNO-Where (building-to-building edition)

Offline campus navigation for the University of Negros Occidental - Recoletos (UNO-R).
It finds the best walking route between two campus buildings with a
multi-criteria Dijkstra's Algorithm and an Indexed Binary Min-Heap, under one
of four route preferences chosen with two switches on the Routes screen:

| Avoid Stairs | Covered Walkway | Route returned |
| --- | --- | --- |
| off | off | Shortest route |
| on | off | Shortest route that uses no walkway with stairs; if none exists, the app says so |
| off | on | Shortest fully covered route; if none exists, the least exposed route (each uncovered meter costs 5x) |
| on | on | Both rules together |

It then shows the exact distance, how much of it is covered, whether it has
stairs, an estimated walking time and turn-by-turn directions.

CIT10333P Data Structures and Algorithms, semestral project (Final iteration, December 2026).

## Group members
| Member | Main responsibilities |
| --- | --- |
| Jasmine A. Loro | Significance, technical terms, class diagram, related literature, data and testing plan, Chapters 4 and 5, future improvements |
| Cassandra G. Obrero | Statement of the problem, SDG alignment, program relevance, conceptual framework, scope, GUI design, Chapter 6 conclusions |
| Jeron J. Puertollano | Development method to use cases, scope, GUI, related literature, data and testing plan, Chapters 4 and 5, distance measurement, recommendations |

Instructor: Mr. Maxil S. Urocay.

## Requirements
* A Java Development Kit (JDK), version 17 or newer. The code uses records, so Java 8 or 11 will not compile it.
  The recorded test runs used OpenJDK 21.
* Nothing else: no external libraries, no database, no internet connection.
* Any operating system that runs a JDK (Windows, macOS, Linux). The app opens a 400 x 820 phone-sized window.

## Installation
1. Install a JDK 17 or newer (for example Eclipse Temurin or Oracle JDK).
2. Check it in a terminal or Command Prompt: `java -version` and `javac -version` must both show 17 or higher.
   If `javac` is not found, the JDK's `bin` folder is not on the PATH.
3. Download this repository (Code > Download ZIP on GitHub, or `git clone`) and extract it.
   On Windows, put it in a folder whose path has no spaces, for example `C:\UNOWhere`.
4. Open a terminal in the extracted folder (the one that holds `run.bat`, `run.sh`, `src` and `data`).
5. On macOS or Linux, make the script executable once: `chmod +x run.sh`.

## Run
The scripts compile the code into `build` and start the program.

| Task | Windows | macOS / Linux |
| --- | --- | --- |
| Graphical app | `run.bat` | `./run.sh` |
| Console app | `run.bat --console` | `./run.sh --console` |
| Automated tests (19 test cases, 236 checks) | `run.bat --test` | `./run.sh --test` |
| Performance benchmarks (B1 to B5) | `run.bat --bench` | `./run.sh --bench` |

Manual compile (from this folder, macOS / Linux):

    javac -encoding UTF-8 --release 17 -d build $(find src test -name "*.java")
    java -cp build com.unor.unowhere.Main
    java -cp build com.unor.unowhere.TestRunner
    java -cp build com.unor.unowhere.PerformanceBenchmark

On Windows (Command Prompt):

    dir /s /b src\*.java test\*.java > sources.txt
    javac -encoding UTF-8 --release 17 -d build @sources.txt
    java -cp build com.unor.unowhere.Main

Always run from this folder so the `data` folder is found.
A test run should end with `checks passed: 236 failed: 0`; the recorded output is in `docs/test_results_2026-12-10.txt`.

## Sample data
* `data/locations.csv`: 31 campus locations, building codes 101 to 131 (for example 110 Gymnasium, 112 Main Gate, 125 Sta. Monica Retreat House).
* `data/paths.csv`: 32 walkways (30 original walkways and 2 alternate walkways added by the group).
  The distances were measured with the Google Maps Measure distance tool, not on the ground.
  The `has_stairs` and `is_covered` values were recorded by the group from first-hand knowledge of the campus
  (8 walkways have stairs, 22 are covered); see the comments at the top of the file.
* `data/map_layout.csv`: the shapes of the background map, traced from the UNO-R Locator Map (not to scale).
* `test/regression_baseline.csv`: 3,720 expected routes (930 ordered pairs x 4 preferences) from an independent Floyd-Warshall program.

## Sample inputs and expected results
Building names or codes can be typed; suggestions appear after the first letters.

| From | To | Avoid Stairs | Covered Walkway | Expected result |
| --- | --- | --- | --- | --- |
| Gymnasium (110) | Sta. Monica Retreat House (125) | off | off | Shortest route: 536.65 m, 9 walkways, about 7 min, 4 walkways with stairs |
| Gymnasium | Sta. Monica Retreat House | on | off | Stair-free route: 687.47 m, 12 walkways, about 9 min; notice that it is 150.82 m longer than the shortest route |
| Auditorium | Gymnasium | off | on | Fully covered route: 386.91 m (shortest is 294.02 m) |
| Gymnasium | Tennis Court | off | on | No fully covered route: least exposed route of 604.67 m, 554.32 m of it covered |
| Main Gate | Fray Luis de Leon Library | on | off | Message: no stair-free route connects the two buildings |
| gym | (any) | | | Not accepted until one building is chosen: Mini Gym and Gymnasium are both suggested |

Console example (`run.bat --console`), with what you type after each prompt:

    > route
    From: Gymnasium
    To: Sta. Monica Retreat House
    Avoid stairs? (y/N): y
    Covered walkways? (y/N): n
     Gymnasium -> Sta. Monica Retreat House [Stair-free]
     distance : 687.47 m
     time : 9 min
     walkways : 12
     stairs : none
     covered : 472.68 m
     note : It is 150.82 m longer than the shortest route (536.65 m).
     1. ...numbered directions...

Other console commands: `directory` (A to Z list, Merge Sort), `find st` (names that start with "st", Binary Search),
`suggest gym` (Trie suggestions), `history` (recent searches, newest first), `help`, `quit`.

## Completed functions
| Function | Where in the app | Main classes | Tests |
| --- | --- | --- | --- |
| Load and validate the campus data from CSV files | Before the Explore screen opens | CsvCampusDataLoader, CampusGraph | TC-06, TC-08, TC-12, TC-14 |
| Autocomplete search by name or building code | Starting From and Destination fields | SearchIndex (Trie + HashMap), AutocompleteField | TC-03, TC-15; GT-08 |
| Alphabetical directory with search | Directory screen | CampusDirectory, MergeSort, BinarySearch | TC-04, TC-05 |
| Shortest route | Find Best Route | DijkstraPathfinder, MinHeap | TC-01, TC-07, TC-16 |
| Stair-free route, with a message when none exists | Avoid Stairs switch | DijkstraPathfinder, RoutePreference | TC-18, TC-19; GT-11 |
| Covered route, with the least exposed fallback | Covered Walkway switch | DijkstraPathfinder, RoutePreference | TC-18, TC-19 |
| Turn-by-turn directions | Result screen | SimpleStack, DirectionGenerator | TC-02, TC-09 |
| Walking time and arrival time (1.30 m/s) | Result screen | TravelTimeEstimator | TC-09 |
| Route drawn on the map, with zoom and drag | Result screen, Map Overview | MapCanvas | GT-09 |
| Recent search history (10 entries) and replay | History screen | SearchHistory, SimpleStack | TC-10; GT-10 |
| Console version of the app | `--console` | ConsoleView | |
| Automated tests and regression against Floyd-Warshall | `--test` | TestRunner, tools/generate_baseline.py | TC-01 to TC-19 (236 checks) |
| Performance benchmarks | `--bench` | PerformanceBenchmark | B1 to B5 |

## Known limitations
* Distances come from the Google Maps Measure distance tool and were not measured on the ground; the walking-time estimates share that uncertainty.
* Each location is one vertex: routes go building to building, not to rooms, entrances or junctions.
* Five of the 31 building positions on the map are estimated (marked `ESTIMATED` in `locations.csv`). They affect only the drawing, not the distances.
* The data is static: there are no live closures, construction, crowding or time-of-day changes. Restart the app after editing the CSV files.
* The user chooses the starting building; there is no GPS positioning.
* The ETA assumes one average walking speed (1.30 m/s) for everyone and does not include waiting or climbing time.
* From the Main Gate, the only stair-free route is the 39.21 m walkway to St. Augustine Hall: every walkway that leads on from that hall has stairs, so every route from the Main Gate to the other 29 buildings uses stairs.
* It is a Java desktop application in a phone-sized window, not an installable Android or iOS app.
* The search history is kept in memory only and is cleared when the app closes.
* The interface was not tested with target users; the user-acceptance survey was outside the scope of the study.

## Folders
* `src/com/unor/unowhere`: the application, organized as Model-View-Controller.
* `model`: Building, Edge, Route, RouteStep, RouteResult, RoutePreference, SearchHistoryEntry, MapShape (records where possible).
* `view`: the phone-style Swing screens, the map and the console view.
* `controller`: NavigationController, SearchIndex (Trie + HashMap), CampusDirectory, SearchHistory.
* `data`: file handling, i.e. the CSV loader, the validation and the building classifier.
* `structures`: hand-built CampusGraph (adjacency list), MinHeap, SimpleStack, Trie.
* `algorithm`: Dijkstra, Merge Sort, Binary Search, directions and ETA.
* `config`, `util`: settings and formatting.
* `test`: TestRunner (TC-01 to TC-19), `regression_baseline.csv`, PerformanceBenchmark (B1 to B5) and its recorded `benchmark_results.csv`.
* `docs`: recorded test and benchmark output, GUI checks, screenshots and class diagrams of this version.
* `data`: `locations.csv`, `paths.csv`, `map_layout.csv`.
* `tools`: development tools that are not part of the app: ScreenshotTool (documentation screenshots), GuiWalkthroughTool (the figures of the Step-by-Step GUI documentation), GuiCheckTool (GT-08 to GT-11), DiagramTool (class-diagram sources) and generate_baseline.py (regression baseline).

## Editing the data (no Java changes needed)
* `locations.csv`: building_code, building_name, x, y, position_source.
  x and y are map coordinates and are used only for drawing. `ESTIMATED` marks buildings that
  are not labeled on the reference map. On December 9, 2026, the group plotted 11 buildings on
  the Locator Map; 5 positions remain ESTIMATED. The building type is derived from the name automatically.
* `paths.csv`: source_building, target_building, distance_meters, direction, reverse_direction,
  has_stairs, is_covered. The last two are required and must be `true` or `false` (yes/no and 1/0 also work).
  Distances must be between 0.5 and 5,000 m. Two buildings may have more than one walkway between them
  (for example stairs and a ramp); a row is ignored only if an existing walkway is at least as short and at least as accessible.
* `map_layout.csv`: the shapes of the background map.
* After changing the data, restart the app, then regenerate `test/regression_baseline.csv` so that the
  regression test (TC-16) compares against the new distances:
  `python3 tools/generate_baseline.py data/locations.csv data/paths.csv > test/regression_baseline.csv`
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

GuiCheckTool supports, but does not replace, the manual sign-off of GT-08 to GT-11 (done by hand on December 9, 2026).
