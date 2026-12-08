# Development tool: regenerates test/regression_baseline.csv after the data changes.
#
# Usage (from the project folder):
#   python3 tools/generate_baseline.py data/locations.csv data/paths.csv > test/regression_baseline.csv
#
# Independent oracle for TC-16: Floyd-Warshall all-pairs shortest paths over
# data/*.csv, written separately from the Java code, for all four route
# preferences. It applies the same rules as DijkstraPathfinder:
#   SHORTEST              every walkway, cost = metres
#   AVOID_STAIRS          walkways with stairs removed (no fallback)
#   COVERED               strict: covered walkways only; if no such route,
#                         relaxed: every walkway, uncovered metres x PENALTY
#   COVERED_AVOID_STAIRS  as COVERED, with walkways with stairs removed in both passes
# The expected distance is always the real walking distance in metres.
import csv
import itertools
import sys

PENALTY = 5.0  # must equal AppConfig.UNCOVERED_PENALTY_MULTIPLIER
INF = float("inf")
TRUE = {"true", "yes", "y", "1"}
PREFERENCES = [
    ("SHORTEST", False, False),
    ("AVOID_STAIRS", True, False),
    ("COVERED", False, True),
    ("COVERED_AVOID_STAIRS", True, True),
]


def rows(path):
    with open(path, encoding="utf-8-sig") as handle:
        lines = (l for l in handle if l.strip() and not l.lstrip().startswith("#"))
        return [[cell.strip() for cell in row] for row in csv.reader(lines)]


def read_walkways(locations_path, paths_path):
    locations = rows(locations_path)
    codes = [r[0] for r in locations]
    index = {}
    for i, r in enumerate(locations):
        index[r[0].lower()] = i
        index[r[1].lower()] = i
    walkways = []
    for r in rows(paths_path):
        a, b = index[r[0].lower()], index[r[1].lower()]
        metres = float(r[2].lower().rstrip("m").strip())
        walkways.append((a, b, metres, r[5].lower() in TRUE, r[6].lower() in TRUE))
    return codes, walkways


def floyd_warshall(n, walkways, avoid_stairs, covered_only, strict):
    """Returns (cost, nxt, metres_of) where metres_of[i][j] is the metres of the chosen walkway i-j."""
    cost = [[0.0 if i == j else INF for j in range(n)] for i in range(n)]
    metres_of = [[0.0] * n for _ in range(n)]
    nxt = [[j if i == j else -1 for j in range(n)] for i in range(n)]
    for a, b, metres, stairs, covered in walkways:
        if avoid_stairs and stairs:
            continue
        if covered_only and strict and not covered:
            continue
        weight = metres * PENALTY if (covered_only and not strict and not covered) else metres
        if weight < cost[a][b]:
            cost[a][b] = cost[b][a] = weight
            metres_of[a][b] = metres_of[b][a] = metres
            nxt[a][b], nxt[b][a] = b, a
    for k in range(n):
        for i in range(n):
            if cost[i][k] == INF:
                continue
            for j in range(n):
                through = cost[i][k] + cost[k][j]
                if through < cost[i][j] - 1e-9:
                    cost[i][j] = through
                    nxt[i][j] = nxt[i][k]
    return cost, nxt, metres_of


def walk(i, j, nxt, metres_of):
    """Real metres and number of walkways along the reconstructed path i -> j."""
    metres, hops = 0.0, 0
    while i != j:
        step = nxt[i][j]
        metres += metres_of[i][step]
        hops += 1
        i = step
    return metres, hops


def main():
    codes, walkways = read_walkways(sys.argv[1], sys.argv[2])
    n = len(codes)
    out = csv.writer(sys.stdout, lineterminator="\n")
    print("# Regression baseline: for every ordered pair of buildings and every route preference,")
    print("# the outcome, the real walking distance and the number of walkways, computed")
    print("# independently (Python Floyd-Warshall, tools/generate_baseline.py) from data/*.csv.")
    print("# columns: from_code,to_code,preference,outcome,expected_distance_meters,expected_walkways")
    for name, avoid_stairs, covered_only in PREFERENCES:
        strict = floyd_warshall(n, walkways, avoid_stairs, covered_only, True)
        relaxed = floyd_warshall(n, walkways, avoid_stairs, covered_only, False) if covered_only else None
        for i, j in itertools.permutations(range(n), 2):
            if strict[0][i][j] < INF:
                outcome, (metres, hops) = "FOUND", walk(i, j, strict[1], strict[2])
            elif relaxed is not None and relaxed[0][i][j] < INF:
                outcome, (metres, hops) = "FOUND_WITH_FALLBACK", walk(i, j, relaxed[1], relaxed[2])
            else:
                out.writerow([codes[i], codes[j], name, "UNREACHABLE", "", ""])
                continue
            out.writerow([codes[i], codes[j], name, outcome, f"{metres:.2f}", hops])


if __name__ == "__main__":
    main()
