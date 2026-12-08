package com.unor.unowhere.tools;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Development tool (not part of the application): writes the Mermaid source
 * of every class-diagram figure. Members are read by reflection from the
 * compiled classes, so a diagram can never show a field or method that does
 * not exist in the code. Compile the sources with -parameters so parameter
 * names are available.
 * java -cp build com.unor.unowhere.tools.DiagramTool <outputFolder>
 */
public final class DiagramTool {

    private static final String P = "com.unor.unowhere.";

    private DiagramTool() {
    }

    /** One figure: title, the classes drawn in full, and relationship lines. */
    private record Figure(String id, String title, String[] classes, String[] relations, String[] refs) {
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "diagrams");
        out.mkdirs();
        for (Figure figure : figures()) {
            String text = render(figure);
            Files.writeString(new File(out, "UNOWhere_Fig" + figure.id().replace('.', '_') + ".mmd").toPath(),
                    text, StandardCharsets.UTF_8);
            System.out.println("wrote figure " + figure.id());
        }
    }

    private static List<Figure> figures() {
        List<Figure> list = new ArrayList<>();
        list.add(new Figure("4.5.1a", "Core Data Structures: Campus Graph, Min-Heap and Stack",
                new String[] {"structures.CampusGraph", "structures.MinHeap","structures.SimpleStack"},
                new String[] {"CampusGraph \"1\" *-- \"0..*\" Building : vertices",
            "CampusGraph \"1\" *-- \"0..*\" Edge : adjacency lists",
            "DijkstraPathfinder ..> MinHeap : priority queue",
            "DijkstraPathfinder ..> SimpleStack : path reversal",
            "SearchHistory *-- SimpleStack : history stack"},
                new String[] {"Building", "Edge", "DijkstraPathfinder", "SearchHistory"}));
        list.add(new Figure("4.5.1b", "Core Data Structures: Prefix Tree (Trie)",
                new String[] {"structures.Trie", "structures.Trie$TrieNode"},
                new String[] {"Trie *-- \"1\" TrieNode : root",
            "TrieNode *-- \"0..*\" TrieNode : children",
            "SearchIndex *-- \"1\" Trie : autocomplete"},
                new String[] {"SearchIndex"}));
        list.add(new Figure("4.5.2a", "File Handling: Configuration, CSV Loading and Classification",
                new String[] {"config.AppConfig", "data.CampusDataLoader","data.CsvCampusDataLoader",
            "data.CampusDataException", "data.BuildingClassifier"},
                new String[] {"CsvCampusDataLoader ..|> CampusDataLoader",
            "CsvCampusDataLoader ..> AppConfig : file names, limits",
            "CsvCampusDataLoader ..> BuildingClassifier : building type",
            "CsvCampusDataLoader ..> CampusDataException : throws",
            "CsvCampusDataLoader ..> CampusDataSet : creates",
            "CampusDataException --|> RuntimeException"},
                new String[] {"CampusDataSet", "RuntimeException"}));
        list.add(new Figure("4.5.2b", "Models: Data Set, Buildings and Map Shapes",
                new String[] {"data.CampusDataSet", "model.Building", "model.BuildingType","model.MapShape"},
                new String[] {"CampusDataSet o-- \"1\" CampusGraph : graph",
            "CampusDataSet o-- \"0..*\" MapShape : mapShapes",
            "Building --> \"1\" BuildingType : type",
            "CampusGraph *-- \"0..*\" Building"},
                new String[] {"CampusGraph"}));
        list.add(new Figure("4.5.2c", "Models: Walkway Edges and Routes",
                new String[] {"model.Edge", "model.Route"},
                new String[] {"Route o-- \"1..*\" Building : stops",
            "Route o-- \"0..*\" Edge : segments",
            "Route ..> TravelTimeEstimator : ETA",
            "CampusGraph *-- \"0..*\" Edge"},
                new String[] {"Building", "TravelTimeEstimator", "CampusGraph"}));
        list.add(new Figure("4.5.2d", "Models: Route Results, Steps, Preferences and Search-History Entries",
                new String[] {"model.RouteResult", "model.RouteStep","model.SearchHistoryEntry",
            "model.RoutePreference"},
                new String[] {"RouteResult o-- \"0..1\" Route : route",
            "RouteResult o-- \"0..*\" RouteStep : steps",
            "RouteResult --> \"1\" RoutePreference : preference",
            "SearchHistoryEntry --> \"1\" RoutePreference : preference",
            "SearchHistory o-- \"0..*\" SearchHistoryEntry"},
                new String[] {"Route", "SearchHistory"}));
        list.add(new Figure("4.5.3a", "Algorithms: Multi-Criteria Dijkstra's Algorithm",
                new String[] {"algorithm.DijkstraPathfinder", "algorithm.PathSearchResult",
            "algorithm.PathSearchOutcome"},
                new String[] {"DijkstraPathfinder --> \"1\" CampusGraph : graph",
            "DijkstraPathfinder ..> MinHeap : extractMin / decreaseKey",
            "DijkstraPathfinder ..> SimpleStack : reconstructRoute",
            "DijkstraPathfinder ..> PathSearchResult : returns",
            "PathSearchResult --> \"1\" PathSearchOutcome : outcome",
            "PathSearchResult o-- \"0..1\" Route : route",
            "PathSearchResult --> \"1\" RoutePreference : preference",
            "DijkstraPathfinder ..> RoutePreference : isEdgeAllowed / edgeCost",
            "DijkstraPathfinder ..> AppConfig : UNCOVERED_PENALTY_MULTIPLIER"},
                new String[] {"CampusGraph", "MinHeap", "SimpleStack", "Route", "RoutePreference", "AppConfig"}));
        list.add(new Figure("4.5.3b", "Algorithms: Merge Sort and Binary Search",
                new String[] {"algorithm.MergeSort", "algorithm.BinarySearch"},
                new String[] {"CampusDirectory ..> MergeSort : sort A to Z",
            "CampusDirectory ..> BinarySearch : findExact / prefixRange"},
                new String[] {"CampusDirectory"}));
        list.add(new Figure("4.5.3c", "Algorithms: Directions, Travel Time and Formatting",
                new String[] {"algorithm.DirectionGenerator", "algorithm.TravelTimeEstimator","util.Formatting"},
                new String[] {"DirectionGenerator ..> Route : reads",
            "DirectionGenerator ..> RouteStep : creates",
            "DirectionGenerator ..> Formatting : distances",
            "TravelTimeEstimator ..> AppConfig : WALKING_SPEED_MPS"},
                new String[] {"Route", "RouteStep", "AppConfig"}));
        list.add(new Figure("4.5.4a", "Controller: Navigation Controller",
                new String[] {"controller.NavigationController"},
                new String[] {"NavigationController ..> CampusDataSet : built from",
            "NavigationController --> \"1\" CampusGraph : graph",
            "NavigationController *-- \"1\" SearchIndex",
            "NavigationController *-- \"1\" CampusDirectory",
            "NavigationController *-- \"1\" SearchHistory",
            "NavigationController *-- \"1\" DijkstraPathfinder",
            "NavigationController ..> DirectionGenerator : steps",
            "NavigationController ..> RouteResult : returns",
            "NavigationController ..> RoutePreference : planRoute(..., preference)"},
                new String[] {"CampusDataSet", "CampusGraph", "SearchIndex", "CampusDirectory","SearchHistory",
            "DijkstraPathfinder", "DirectionGenerator", "RouteResult", "RoutePreference"}));
        list.add(new Figure("4.5.4b", "Controller: Search Index and Search Entries",
                new String[] {"controller.SearchIndex", "controller.SearchEntry"},
                new String[] {"SearchIndex *-- \"0..*\" SearchEntry : entries",
            "SearchIndex *-- \"1\" Trie : trie",
            "SearchIndex ..> CampusGraph : indexes buildings",
            "SearchIndex ..> AppConfig : MAX_SUGGESTIONS"},
                new String[] {"Trie", "CampusGraph", "AppConfig"}));
        list.add(new Figure("4.5.4c", "Controller: Campus Directory and Search History",
                new String[] {"controller.CampusDirectory", "controller.SearchHistory"},
                new String[] {"CampusDirectory o-- \"0..*\" Building : sorted",
            "CampusDirectory ..> MergeSort",
            "CampusDirectory ..> BinarySearch",
            "SearchHistory *-- \"1\" SimpleStack : stack",
            "SearchHistory ..> SearchHistoryEntry : stores"},
                new String[] {"Building", "MergeSort", "BinarySearch", "SimpleStack","SearchHistoryEntry"}));
        list.add(new Figure("4.5.5a", "View: Entry Point and Main Window",
                new String[] {"Main", "view.MainFrame", "view.MainFrame$NavItem"},
                new String[] {"Main ..> CsvCampusDataLoader : load()",
            "Main ..> NavigationController : creates",
            "Main ..> MainFrame : GUI mode",
            "Main ..> ConsoleView : console mode",
            "MainFrame --|> JFrame",
            "MainFrame --> \"1\" NavigationController : controller",
            "MainFrame *-- \"4\" NavItem : bottom navigation",
            "MainFrame *-- \"1\" HomeScreen",
            "MainFrame *-- \"1\" RouteScreen",
            "MainFrame *-- \"1\" ResultScreen",
            "MainFrame *-- \"1\" DirectoryScreen",
            "MainFrame *-- \"1\" HistoryScreen",
            "MainFrame *-- \"1\" MapOverviewScreen"},
                new String[] {"CsvCampusDataLoader", "NavigationController", "ConsoleView","JFrame", "HomeScreen",
            "RouteScreen", "ResultScreen", "DirectoryScreen", "HistoryScreen","MapOverviewScreen"}));
        list.add(new Figure("4.5.5b", "View: Explore, Routes and Result Screens",
                new String[] {"view.HomeScreen", "view.RouteScreen", "view.ResultScreen"},
                new String[] {"RouteScreen *-- \"2\" AutocompleteField : from / to",
            "RouteScreen --> NavigationController : planRoute()",
            "RouteScreen *-- \"2\" ToggleSwitch : Covered Walkway / Avoid Stairs",
            "RouteScreen ..> RoutePreference : getPreference()",
            "RouteScreen ..> MainFrame : showResult()",
            "ResultScreen *-- \"1\" MapCanvas : route map",
            "ResultScreen ..> RouteResult : display()",
            "HomeScreen ..> MainFrame : navigation"},
                new String[] {"AutocompleteField", "NavigationController", "MainFrame","MapCanvas", "RouteResult",
            "ToggleSwitch", "RoutePreference"}));
        list.add(new Figure("4.5.5c", "View: Directory, History and Map Overview Screens",
                new String[] {"view.DirectoryScreen", "view.HistoryScreen","view.MapOverviewScreen"},
                new String[] {"DirectoryScreen --> NavigationController : searchDirectory()",
            "HistoryScreen --> NavigationController : getRecentSearches() / replay()",
            "MapOverviewScreen --> NavigationController",
            "MapOverviewScreen *-- \"1\" MapCanvas : map",
            "DirectoryScreen ..> MainFrame : useAsStart / useAsDestination",
            "MapOverviewScreen ..> MainFrame : useAsStart / useAsDestination"},
                new String[] {"NavigationController", "MapCanvas", "MainFrame"}));
        list.add(new Figure("4.5.5d", "View: Campus Map Canvas and Autocomplete Field",
                new String[] {"view.MapCanvas", "view.AutocompleteField","view.AutocompleteField$SuggestionRenderer"},
                new String[] {"MapCanvas --> \"1\" CampusGraph : graph",
            "MapCanvas o-- \"0..*\" MapShape : shapes",
            "MapCanvas --> \"0..1\" Route : route",
            "AutocompleteField --> \"1\" NavigationController : suggest()",
            "AutocompleteField *-- \"1\" SuggestionRenderer",
            "AutocompleteField --> \"0..1\" SearchEntry : selectedEntry",
            "MapCanvas --|> JPanel",
            "AutocompleteField --|> JPanel"},
                new String[] {"CampusGraph", "MapShape", "Route", "NavigationController","SearchEntry", "JPanel"}));
        list.add(new Figure("4.5.5e", "View: Shared Widgets and Console View",
                new String[] {"view.Ui", "view.Ui$RoundedPanel", "view.Ui$PillButton","view.Ui$ToggleSwitch",
            "view.ConsoleView"},
                new String[] {"Ui *-- RoundedPanel : nested class",
            "Ui *-- PillButton : nested class",
            "Ui *-- ToggleSwitch : nested class",
            "ToggleSwitch --|> JToggleButton",
            "RoundedPanel --|> JPanel",
            "PillButton --|> JButton",
            "ConsoleView --> \"1\" NavigationController : controller",
            "ConsoleView ..> Formatting"},
                new String[] {"NavigationController", "Formatting", "JPanel", "JButton", "JToggleButton"}));
        return list;
    }

    // ------------------------------------------------------------------ render
    private static String render(Figure figure) throws ClassNotFoundException {
        StringBuilder s = new StringBuilder();
        s.append("---\nconfig:\n  look: classic\n  htmlLabels: false\n  theme: neutral\n  class:\n")
                .append("    hideEmptyMembersBox: true\n---\nclassDiagram\n");
        s.append(" %% Figure ").append(figure.id()).append(" - ").append(figure.title()).append('\n');
        s.append(" %% Members generated by reflection from the compiled classes.\n");
        s.append(" direction TB\n\n");
        for (String name : figure.classes()) {
            s.append(renderClass(Class.forName(P + name))).append('\n');
        }
        for (String ref : figure.refs()) {
            s.append(" class ").append(ref).append(" {\n <<see other figure>>\n  }\n");
            s.append(" style ").append(ref).append(" fill:#ffffff,stroke:#888888,stroke-dasharray: 5 5\n");
        }
        s.append('\n');
        for (String relation : figure.relations()) {
            s.append(" ").append(relation).append('\n');
        }
        return s.toString();
    }

    private static String renderClass(Class<?> type) {
        StringBuilder s = new StringBuilder();
        String name = type.getSimpleName() + (type.getTypeParameters().length > 0 ? "~T~" : "");
        s.append(" class ").append(name).append(" {\n");
        if (type.isInterface()) {
            s.append(" <<interface>>\n");
        } else if (type.isEnum()) {
            s.append(" <<enumeration>>\n");
        } else if (type.isRecord()) {
            s.append(" <<record>>\n");
        } else if (Modifier.isAbstract(type.getModifiers())) {
            s.append(" <<abstract>>\n");
        }
        List<String> componentNames = new ArrayList<>();
        if (type.isRecord()) {
            for (RecordComponent component : type.getRecordComponents()) {
                componentNames.add(component.getName());
            }
        }
        String source = sourceOf(type);
        // fields, in source order
        Map<String, Integer> collapsed = new LinkedHashMap<>();
        Field[] fields = type.getDeclaredFields();
        java.util.Arrays.sort(fields, java.util.Comparator.comparingInt(f -> declaration(source,
                "(?m)^\\s+(private|public|protected)[^\\n(]*\\s" + f.getName() + "\\s*(=|;)")));
        for (Field field : fields) {
            if (field.isSynthetic() || field.getName().equals("serialVersionUID")
                    || field.getName().startsWith("$")) {
                continue;
            }
            if (type.isEnum() && field.isEnumConstant()) {
                s.append(" ").append(field.getName()).append('\n');
                continue;
            }
            int mod = field.getModifiers();
            boolean constant = Modifier.isStatic(mod) && Modifier.isFinal(mod) && Modifier.isPublic(mod);
            if (type.getSimpleName().equals("Ui") && constant) {
                String kind = simple(field.getGenericType());
                collapsed.merge(kind, 1, Integer::sum);
                continue;
            }
            s.append("  ").append(visibility(mod)).append(simple(field.getGenericType())).append(' ')
                    .append(field.getName()).append(Modifier.isStatic(mod) ? "$" : "").append('\n');
        }
        for (Map.Entry<String, Integer> group : collapsed.entrySet()) {
            s.append(" +").append(group.getKey()).append(" constants x").append(group.getValue())
                    .append("$\n");
        }
        // constructors
        if (!type.isInterface() && !type.isEnum()) {
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                if (constructor.isSynthetic()) {
                    continue;
                }
                s.append("  ").append(visibility(constructor.getModifiers())).append(type.getSimpleName())
                        .append('(').append(params(constructor.getParameters(),type)).append(")\n");
            }
        }
        // methods, in source order
        Method[] methods = type.getDeclaredMethods();
        java.util.Arrays.sort(methods, java.util.Comparator.comparingInt(m -> declaration(source,
                "(?m)^\\s+(public|private|protected|static)[^\\n;=(]*\\s" + m.getName() + "\\(")));
        for (Method method : methods) {
            if (method.isSynthetic() || method.isBridge() || method.getName().startsWith("lambda$")) {
                continue;
            }
            if (type.isEnum() && (method.getName().equals("values") || method.getName().equals("valueOf"))) {
                continue;
            }
            if (type.isRecord() && (componentNames.contains(method.getName()) && method.getParameterCount() == 0
                    || method.getName().equals("equals") || method.getName().equals("hashCode"))) {
                continue; // generated record members
            }
            int mod = method.getModifiers();
            s.append(" ").append(visibility(mod)).append(method.getName()).append('(')
                    .append(params(method.getParameters(), type)).append(')')
                    .append(Modifier.isStatic(mod) ? "$" : "")
                    .append(' ').append(simple(method.getGenericReturnType())).append('\n');
        }
        s.append(" }\n");
        return s.toString();
    }

    /** Source text of the file that declares the class (outer file for nested classes). */
    private static String sourceOf(Class<?> type) {
        Class<?> top = type;
        while (top.getEnclosingClass() != null) {
            top = top.getEnclosingClass();
        }
        File file = new File("src/" + top.getName().replace('.', '/') + ".java");
        try {
            String text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            if (type != top) {
                int start = text.indexOf("class " + type.getSimpleName());
                return start < 0 ? text : text.substring(start);
            }
            return text;
        } catch (Exception missing) {
            return "";
        }
    }

    /** Index of the first line in the source that matches a declaration pattern. */
    private static int declaration(String source, String regex) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(regex).matcher(source);
        return matcher.find() ? matcher.start() : Integer.MAX_VALUE;
    }

    private static String params(Parameter[] parameters, Class<?> owner) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        // inner (non-static) classes receive the outer instance as a hidden first parameter
        if (owner.isMemberClass() && !Modifier.isStatic(owner.getModifiers()) && parameters.length > 0
                && parameters[0].isImplicit()) {
            start = 1;
        }
        for (int i = start; i < parameters.length; i++) {
            parts.add(parameters[i].getName() + ": " + simple(parameters[i].getParameterizedType()));
        }
        return String.join(", ", parts);
    }

    private static String visibility(int mod) {
        if (Modifier.isPublic(mod)) {
            return "+";
        }
        if (Modifier.isPrivate(mod)) {
            return "-";
        }
        if (Modifier.isProtected(mod)) {
            return "#";
        }
        return "~";
    }

    /** Short type name with generics written the Mermaid way: List~Building~. */
    private static String simple(Type type) {
        String text = type.getTypeName();
        text = text.replaceAll("([a-z0-9_]+\\.)+", "").replace('$', '.');
        // keep only the innermost name for nested classes, e.g. Trie.TrieNode -> TrieNode
        text = text.replaceAll("\\b[A-Z][A-Za-z0-9]*\\.([A-Z])", "$1");
        text = text.replace("? super ", "").replace("? extends ", "");
        return text.replace('<', '~').replace('>', '~').replace(", ", ",");
    }
}
