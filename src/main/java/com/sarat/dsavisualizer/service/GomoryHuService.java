package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Gomory-Hu tree (Phase 32, Graphs v4): a tree on the
 * same vertices such that the minimum s-t cut value for
 * every pair (s, t) equals the minimum edge weight on
 * the tree path between them. Built by component
 * splitting: start with one component holding every
 * vertex; repeatedly take a component with at least two
 * vertices, compute a minimum s-t cut inside it (every
 * other component contracted to one supernode), split
 * the component along the cut, and join the two halves
 * with a tree edge weighted by the cut value. Existing
 * tree edges of the split component are rewired to the
 * half their supernode landed on.
 *
 * <p>Step shape follows the Stoer-Wagner component
 * pattern: {@code nodes} are the current components (id
 * = value = smallest member id, {@code label} =
 * comma-joined member ids when merged, circular layout
 * by component position), {@code edges} are the
 * Gomory-Hu tree edges built so far (weight = cut
 * value, in creation order). Build (line 2, one node,
 * no edges, {@code data} = [0]); one Step per cut (line
 * 3, {@code data} = [cut value], {@code highlight} =
 * [the two new component ids], {@code sorted} = the
 * S-side original members); final (line 0, {@code data}
 * = [minimum tree edge weight], {@code highlight} =
 * [endpoints of the first minimum-weight tree edge in
 * tree-edge order], edges = the full tree). Cut
 * messages state the s-t pair, the value and the
 * partition.</p>
 *
 * <p>Pinned rules (the sim's, {@code
 * ~/workspace/.tmp/p32-sim/sims_graphs.py}): the split
 * component is the lowest-index one with &gt;= 2
 * members; s and t are its two smallest members; the
 * min s-t cut is Edmonds-Karp with BFS neighbours in
 * ascending node-id order; the S-side is the set
 * reachable from s in the residual graph. The sim
 * verifies the tree against all-pairs min cuts.</p>
 *
 * <p>Demo (undirected), the Stoer-Wagner graph, edges:
 * 0-1:3, 0-2:2, 1-2:4, 1-3:2, 2-3:3. Cuts: (0,1) = 5
 * with S = {0}; (1,2) = 8 with S = {1}; (2,3) = 5 with
 * S = {2}. Tree: (0,1,5), (1,2,8), (2,3,5). Trace: 1
 * build + 3 cuts + final = 5 steps.</p>
 *
 * <p>The controller validates the input (graphEdges
 * non-empty, weights &gt;= 1, node ids 0..9, graph
 * connected; no start needed); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class GomoryHuService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CUT = 3;
    private static final int LINE_FINAL = 0;

    /** Gomory-Hu tree of the undirected edge list. */
    public List<Step> gomoryHu(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        if (edges.isEmpty()) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Graph is empty.", LINE_FINAL));
            return steps;
        }
        Set<Integer> nodeSet = new TreeSet<>();
        for (int[] e : edges) {
            nodeSet.add(e[0]);
            nodeSet.add(e[1]);
        }
        List<Integer> nodes = new ArrayList<>(nodeSet);
        int n = nodes.size();
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pos.put(nodes.get(i), i);
        }
        // Work in dense positions.
        List<int[]> posEdges = new ArrayList<>();
        for (int[] e : edges) {
            posEdges.add(new int[]{pos.get(e[0]), pos.get(e[1]), e[2]});
        }
        if (!connected(n, posEdges)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Gomory-Hu needs a connected graph.",
                    LINE_FINAL, snapshotNodes(nodes),
                    snapshotEdges(edges)));
            return steps;
        }

        List<Set<Integer>> comps = new ArrayList<>();
        Set<Integer> all = new TreeSet<>();
        for (int i = 0; i < n; i++) {
            all.add(i);
        }
        comps.add(all);
        // Tree edges in creation order: [compIdxA, compIdxB, w].
        List<int[]> treeEdges = new ArrayList<>();
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Gomory-Hu: start with all " + n
                        + " vertices in one component.",
                LINE_BUILD, snapshotComps(comps, nodes),
                snapshotTree(treeEdges, comps, nodes)));

        while (true) {
            int idx = -1;
            for (int i = 0; i < comps.size(); i++) {
                if (comps.get(i).size() >= 2) {
                    idx = i;
                    break;
                }
            }
            if (idx < 0) {
                break;
            }
            Set<Integer> comp = comps.get(idx);
            List<Integer> members = new ArrayList<>(comp);
            int s = members.get(0);
            int t = members.get(1);
            // Contracted graph: members of comp keep their
            // positions; every other component becomes the
            // supernode n + compIdx. Weights are summed.
            Map<String, Integer> contracted = new HashMap<>();
            for (int[] e : posEdges) {
                int uu = contractedId(e[0], comp, comps, n);
                int vv = contractedId(e[1], comp, comps, n);
                if (uu == vv) {
                    continue;
                }
                String key = Math.min(uu, vv) + ":" + Math.max(uu, vv);
                contracted.merge(key, e[2], Integer::sum);
            }
            Set<Integer> idSet = new TreeSet<>();
            idSet.add(s);
            idSet.add(t);
            List<int[]> cEdges = new ArrayList<>();
            for (Map.Entry<String, Integer> entry
                    : contracted.entrySet()) {
                String[] p = entry.getKey().split(":");
                int a = Integer.parseInt(p[0]);
                int b = Integer.parseInt(p[1]);
                cEdges.add(new int[]{a, b, entry.getValue()});
                idSet.add(a);
                idSet.add(b);
            }
            List<Integer> ids = new ArrayList<>(idSet);
            Map<Integer, Integer> remap = new HashMap<>();
            for (int i = 0; i < ids.size(); i++) {
                remap.put(ids.get(i), i);
            }
            List<int[]> rEdges = new ArrayList<>();
            for (int[] e : cEdges) {
                rEdges.add(new int[]{remap.get(e[0]), remap.get(e[1]),
                        e[2]});
            }
            int[] cut = minCut(ids.size(), rEdges, remap.get(s),
                    remap.get(t));
            int value = cut[0];
            Set<Integer> side = new HashSet<>();
            for (int i = 1; i < cut.length; i++) {
                side.add(cut[i]);
            }
            Set<Integer> sSide = new TreeSet<>();
            for (int x : comp) {
                if (side.contains(remap.get(x))) {
                    sSide.add(x);
                }
            }
            Set<Integer> tSide = new TreeSet<>(comp);
            tSide.removeAll(sSide);
            // Old neighbours of idx (before the new tree edge).
            List<int[]> oldNeighbours = new ArrayList<>();
            for (int[] te : treeEdges) {
                if (te[0] == idx) {
                    oldNeighbours.add(new int[]{te[1], te[2]});
                } else if (te[1] == idx) {
                    oldNeighbours.add(new int[]{te[0], te[2]});
                }
            }
            comps.set(idx, sSide);
            int newIdx = comps.size();
            comps.add(tSide);
            treeEdges.add(new int[]{idx, newIdx, value});
            // Rewire: each old edge goes to the side its
            // supernode landed on in the cut.
            for (int[] nbr : oldNeighbours) {
                int nbrNode = n + nbr[0];
                int sideOf = remap.containsKey(nbrNode)
                        && side.contains(remap.get(nbrNode))
                        ? idx : newIdx;
                for (int[] te : treeEdges) {
                    if ((te[0] == idx && te[1] == nbr[0])
                            || (te[1] == idx && te[0] == nbr[0])) {
                        if (te[0] == idx) {
                            te[0] = sideOf;
                        } else {
                            te[1] = sideOf;
                        }
                    }
                }
            }
            List<Integer> sSideIds = new ArrayList<>();
            for (int x : sSide) {
                sSideIds.add(nodes.get(x));
            }
            steps.add(new Step(List.of(value),
                    List.of(nodes.get(sSide.iterator().next()),
                            nodes.get(tSide.iterator().next())),
                    List.of(), sSideIds,
                    "Min cut between " + nodes.get(s) + " and "
                            + nodes.get(t) + " = " + value + ": "
                            + memberIds(sSide, nodes) + " | "
                            + memberIds(tSide, nodes) + ".",
                    LINE_CUT, snapshotComps(comps, nodes),
                    snapshotTree(treeEdges, comps, nodes)));
        }

        int minWeight = Integer.MAX_VALUE;
        int[] minEdge = null;
        for (int[] te : treeEdges) {
            if (te[2] < minWeight) {
                minWeight = te[2];
                minEdge = te;
            }
        }
        List<Integer> highlight = minEdge == null ? List.of()
                : List.of(nodes.get(comps.get(minEdge[0]).iterator()
                                .next()),
                        nodes.get(comps.get(minEdge[1]).iterator()
                                .next()));
        steps.add(new Step(List.of(minEdge == null ? 0 : minWeight),
                highlight, List.of(), List.of(),
                "Gomory-Hu tree complete: the minimum cut between "
                        + "any two vertices is the smallest edge "
                        + "weight on their tree path.",
                LINE_FINAL, snapshotComps(comps, nodes),
                snapshotTree(treeEdges, comps, nodes)));
        return steps;
    }

    /** Contracted id of a position: itself inside comp, else n + compIdx. */
    private int contractedId(int x, Set<Integer> comp,
                             List<Set<Integer>> comps, int n) {
        if (comp.contains(x)) {
            return x;
        }
        for (int j = 0; j < comps.size(); j++) {
            if (comps.get(j).contains(x)) {
                return n + j;
            }
        }
        throw new IllegalStateException("node in no component");
    }

    /**
     * Edmonds-Karp min s-t cut on an undirected graph
     * (edges [u, v, w] over 0..m-1, BFS neighbours in
     * ascending order). Returns [cut value, S-side nodes...].
     */
    private int[] minCut(int m, List<int[]> edges, int s, int t) {
        int[][] cap = new int[m][m];
        for (int[] e : edges) {
            cap[e[0]][e[1]] += e[2];
            cap[e[1]][e[0]] += e[2];
        }
        int[][] flow = new int[m][m];
        int total = 0;
        while (true) {
            int[] parent = new int[m];
            for (int i = 0; i < m; i++) {
                parent[i] = -1;
            }
            parent[s] = s;
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(s);
            while (!queue.isEmpty()) {
                int u = queue.poll();
                for (int v = 0; v < m; v++) {
                    if (parent[v] < 0
                            && cap[u][v] - flow[u][v] > 0) {
                        parent[v] = u;
                        queue.add(v);
                    }
                }
            }
            if (parent[t] < 0) {
                break;
            }
            int bottleneck = Integer.MAX_VALUE;
            int x = t;
            while (x != s) {
                int u = parent[x];
                bottleneck = Math.min(bottleneck,
                        cap[u][x] - flow[u][x]);
                x = u;
            }
            x = t;
            while (x != s) {
                int u = parent[x];
                flow[u][x] += bottleneck;
                flow[x][u] -= bottleneck;
                x = u;
            }
            total += bottleneck;
        }
        // S-side: reachable from s in the residual graph.
        Set<Integer> seen = new TreeSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        seen.add(s);
        queue.add(s);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v = 0; v < m; v++) {
                if (!seen.contains(v)
                        && cap[u][v] - flow[u][v] > 0) {
                    seen.add(v);
                    queue.add(v);
                }
            }
        }
        int[] out = new int[seen.size() + 1];
        out[0] = total;
        int i = 1;
        for (int v : seen) {
            out[i++] = v;
        }
        return out;
    }

    /** True when the position graph is connected. */
    private boolean connected(int n, List<int[]> edges) {
        Map<Integer, List<Integer>> adj = new HashMap<>();
        for (int[] e : edges) {
            adj.computeIfAbsent(e[0], k -> new ArrayList<>()).add(e[1]);
            adj.computeIfAbsent(e[1], k -> new ArrayList<>()).add(e[0]);
        }
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        seen.add(0);
        queue.add(0);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v : adj.getOrDefault(u, List.of())) {
                if (seen.add(v)) {
                    queue.add(v);
                }
            }
        }
        return seen.size() == n;
    }

    /** Member ids of a component as "{a,b,c}" (original ids). */
    private String memberIds(Set<Integer> comp, List<Integer> nodes) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (int x : comp) {
            if (!first) {
                sb.append(",");
            }
            sb.append(nodes.get(x));
            first = false;
        }
        return sb.append("}").toString();
    }

    /**
     * Valid undirected edges in input order: [u, v, weight],
     * weight defaulting to 1 for 2-element edges (the
     * Kruskal parse rule). Self-loops are dropped — they
     * carry no cut.
     */
    private List<int[]> parseEdges(List<List<Integer>> graphEdges) {
        List<int[]> edges = new ArrayList<>();
        if (graphEdges == null) {
            return edges;
        }
        for (List<Integer> pair : graphEdges) {
            if (pair == null || (pair.size() != 2 && pair.size() != 3)) {
                continue;
            }
            Integer u = pair.get(0);
            Integer v = pair.get(1);
            if (u == null || v == null || u.equals(v)) {
                continue;
            }
            int w = pair.size() == 3 && pair.get(2) != null
                    ? pair.get(2) : 1;
            edges.add(new int[]{u, v, w});
        }
        return edges;
    }

    /** Circular layout snapshot of plain nodes (bad-input step). */
    private List<NodeDto> snapshotNodes(List<Integer> nodes) {
        List<Set<Integer>> singles = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            singles.add(new TreeSet<>(Set.of(i)));
        }
        return snapshotComps(singles, nodes);
    }

    /**
     * Snapshot of the current components: one node per
     * component (circular layout by position, id = value =
     * smallest member id, label = comma-joined members
     * when merged).
     */
    private List<NodeDto> snapshotComps(List<Set<Integer>> comps,
                                        List<Integer> nodes) {
        List<NodeDto> dtos = new ArrayList<>();
        int n = comps.size();
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            double x = 280 + 200 * Math.cos(angle);
            double y = 160 + 120 * Math.sin(angle);
            int id = nodes.get(comps.get(i).iterator().next());
            NodeDto dto = new NodeDto(id, id, x, y);
            if (comps.get(i).size() > 1) {
                StringBuilder sb = new StringBuilder();
                for (int member : comps.get(i)) {
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(nodes.get(member));
                }
                dto.setLabel(sb.toString());
            }
            dtos.add(dto);
        }
        return dtos;
    }

    /** Tree edges as EdgeDtos (from/to = smallest member ids). */
    private List<EdgeDto> snapshotTree(List<int[]> treeEdges,
                                       List<Set<Integer>> comps,
                                       List<Integer> nodes) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] te : treeEdges) {
            dtos.add(new EdgeDto(
                    nodes.get(comps.get(te[0]).iterator().next()),
                    nodes.get(comps.get(te[1]).iterator().next()),
                    te[2]));
        }
        return dtos;
    }

    /** Input edges as EdgeDtos (bad-input step). */
    private List<EdgeDto> snapshotEdges(List<int[]> edges) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] e : edges) {
            dtos.add(new EdgeDto(e[0], e[1], e[2]));
        }
        return dtos;
    }
}
