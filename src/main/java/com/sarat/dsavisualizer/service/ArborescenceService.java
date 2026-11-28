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
 * Edmonds' minimum spanning arborescence (Phase 32,
 * Graphs v4): the Chu-Liu/Edmonds algorithm for the
 * cheapest directed spanning tree rooted at a given
 * root. Pick the minimum-weight incoming edge per
 * non-root node; if those picks contain a cycle,
 * contract the cycle into one supernode (edges entering
 * the cycle get adjusted cost w - (cost of the selected
 * edge into the entered node)) and recurse; on the way
 * back up, expand each contracted cycle: the edge chosen
 * to enter the cycle stays, the selected edge into that
 * entered node is dropped, the other selected cycle
 * edges stay.
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * ORIGINAL graph throughout (circular layout, directed
 * edges with weight = w, input order) — contraction is
 * narrated in the messages, never rendered as merged
 * nodes. {@code mstEdges} carries the selected edge
 * INDICES (0-based input positions) as single-element
 * lists, sorted ascending; {@code data} = [sum of the
 * ORIGINAL weights of mstEdges]. Build (line 2,
 * mstEdges = [], data = [0]); select (line 3, the picks
 * at this recursion level); cycle (line 4,
 * {@code highlight} = the cycle's original node ids,
 * mstEdges = the current selection); expand (line 5,
 * mstEdges = the assembled edges so far); final (line
 * 0, the chosen edges and their total weight).</p>
 *
 * <p>Pinned rules (the sim's, {@code
 * ~/workspace/.tmp/p32-sim/sims_graphs.py}): ties for
 * the minimum incoming edge go to the lowest input edge
 * index; a contracted cycle's representative is its
 * smallest member; the first cycle found by walking
 * parent pointers (in node order) is the one contracted.
 * Root incoming edges are never selected.</p>
 *
 * <p>Demo (directed), root 0, edges: 0-&gt;1:10,
 * 1-&gt;2:1, 2-&gt;1:1, 2-&gt;3:5, 3-&gt;2:4, 0-&gt;3:8,
 * 1-&gt;3:3. Level 1 picks {1&lt;-2 (1), 2&lt;-1 (1),
 * 3&lt;-1 (3)} — cycle {1,2}; level 2 picks {{1,2}&lt;-3
 * (edge 4), 3&lt;-{1,2} (edge 6)} — cycle {3,{1,2}};
 * level 3 picks {{1,2,3}&lt;-0 (edge 5)}; expanding
 * keeps edges 4 and 2 and drops 6. Chosen edges
 * [2, 4, 5] (2-&gt;1 w1, 3-&gt;2 w4, 0-&gt;3 w8), total
 * weight 13 (brute-force verified). Trace: 1 build +
 * select + cycle + select + cycle + select + expand +
 * expand + final = 9 steps.</p>
 *
 * <p>The controller validates the input (graphEdges
 * non-empty, root present, weights &gt;= 1, node ids
 * 0..9, every non-root node reachable from the root);
 * this method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class ArborescenceService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_SELECT = 3;
    private static final int LINE_CYCLE = 4;
    private static final int LINE_EXPAND = 5;
    private static final int LINE_FINAL = 0;

    /**
     * Edmonds' minimum arborescence on the directed edge
     * list ({@code [u, v]} or {@code [u, v, weight]}),
     * rooted at {@code start}.
     */
    public List<Step> arborescence(List<List<Integer>> graphEdges,
                                   Integer start) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        if (edges.isEmpty() || start == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "A directed graph and a root are "
                            + "needed.",
                    LINE_FINAL));
            return steps;
        }
        Set<Integer> nodeSet = new TreeSet<>();
        for (int[] e : edges) {
            nodeSet.add(e[0]);
            nodeSet.add(e[1]);
        }
        List<Integer> nodes = new ArrayList<>(nodeSet);
        if (!nodes.contains(start)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "The root must be a node in the "
                            + "graph.",
                    LINE_FINAL, snapshotNodes(nodes),
                    snapshotEdges(edges)));
            return steps;
        }
        // Every non-root node must be reachable from the root.
        Map<Integer, List<Integer>> out = new HashMap<>();
        for (int[] e : edges) {
            out.computeIfAbsent(e[0], k -> new ArrayList<>()).add(e[1]);
        }
        Set<Integer> reached = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        reached.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int v : out.getOrDefault(u, List.of())) {
                if (reached.add(v)) {
                    queue.add(v);
                }
            }
        }
        if (!reached.containsAll(nodes)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Every node must be reachable from "
                            + "the root " + start + ".",
                    LINE_FINAL, snapshotNodes(nodes),
                    snapshotEdges(edges)));
            return steps;
        }

        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);
        int n = nodes.size();
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pos.put(nodes.get(i), i);
        }
        // Work in dense positions; edge tuples are
        // [uPos, vPos, weight, originalIndex].
        List<int[]> curEdges = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            curEdges.add(new int[]{pos.get(edges.get(i)[0]),
                    pos.get(edges.get(i)[1]), edges.get(i)[2], i});
        }
        List<Integer> nodeList = new ArrayList<>();
        Map<Integer, Set<Integer>> members = new HashMap<>();
        for (int i = 0; i < n; i++) {
            nodeList.add(i);
            members.put(i, new TreeSet<>(Set.of(i)));
        }
        steps.add(arbStep(List.of(), List.of(),
                "Edmonds' algorithm: cheapest arborescence rooted "
                        + "at " + start + ".",
                LINE_BUILD, nodeDtos, edgeDtos, edges));
        List<Integer> chosen = solve(nodeList, curEdges,
                Set.of(pos.get(start)), members, steps, nodeDtos,
                edgeDtos, edges, nodes);
        if (chosen == null) {
            return List.of(new Step(List.of(), List.of(), List.of(),
                    List.of(), "No arborescence exists for this "
                            + "graph.",
                    LINE_FINAL, nodeDtos, edgeDtos));
        }
        chosen.sort(Integer::compareTo);
        int total = 0;
        for (int i : chosen) {
            total += edges.get(i)[2];
        }
        steps.add(arbStep(List.of(), chosen,
                "Minimum arborescence: edges " + chosen
                        + ", total weight " + total + ".",
                LINE_FINAL, nodeDtos, edgeDtos, edges));
        return steps;
    }

    /**
     * One recursion level: pick the cheapest incoming edge
     * per non-root node, emit the select Step; on a cycle,
     * emit the cycle Step, contract and recurse, then emit
     * the expand Step. Returns the chosen ORIGINAL edge
     * indices, or null when some node has no incoming edge.
     */
    private List<Integer> solve(List<Integer> nodeList,
                                List<int[]> edgeList,
                                Set<Integer> rootSet,
                                Map<Integer, Set<Integer>> members,
                                List<Step> steps,
                                List<NodeDto> nodeDtos,
                                List<EdgeDto> edgeDtos,
                                List<int[]> origEdges,
                                List<Integer> nodes) {
        Map<Integer, int[]> inEdge = new HashMap<>();
        for (int node : nodeList) {
            if (rootSet.contains(node)) {
                continue;
            }
            int[] best = null;
            for (int[] e : edgeList) {
                if (e[1] == node && e[0] != node) {
                    if (best == null || e[2] < best[2]) {
                        best = e;
                    }
                }
            }
            if (best == null) {
                return null;
            }
            inEdge.put(node, best);
        }
        List<Integer> selected = new ArrayList<>();
        for (int[] e : inEdge.values()) {
            selected.add(e[3]);
        }
        selected.sort(Integer::compareTo);
        StringBuilder picks = new StringBuilder();
        for (int node : nodeList) {
            int[] e = inEdge.get(node);
            if (e == null) {
                continue;
            }
            if (picks.length() > 0) {
                picks.append(", ");
            }
            picks.append(label(members, node, nodes)).append("\u2190")
                    .append(label(members, e[0], nodes))
                    .append(" (w").append(origEdges.get(e[3])[2])
                    .append(")");
        }
        steps.add(arbStep(List.of(), selected,
                "Pick the cheapest incoming edge per node: "
                        + picks + ".",
                LINE_SELECT, nodeDtos, edgeDtos, origEdges));

        // Find a cycle among the picks (parent pointers).
        Map<Integer, Integer> parent = new HashMap<>();
        for (Map.Entry<Integer, int[]> entry : inEdge.entrySet()) {
            parent.put(entry.getKey(), entry.getValue()[0]);
        }
        List<Integer> cycle = null;
        for (int startNode : nodeList) {
            if (!parent.containsKey(startNode)) {
                continue;
            }
            Set<Integer> seen = new HashSet<>();
            int x = startNode;
            while (parent.containsKey(x) && !seen.contains(x)) {
                seen.add(x);
                x = parent.get(x);
            }
            if (seen.contains(x)) {
                cycle = new ArrayList<>();
                cycle.add(x);
                int y = parent.get(x);
                while (y != x) {
                    cycle.add(y);
                    y = parent.get(y);
                }
                break;
            }
        }
        if (cycle == null) {
            return new ArrayList<>(selected);
        }
        Set<Integer> cycleSet = new HashSet<>(cycle);
        // Snapshot each cycle supernode's member set NOW:
        // members is mutated by the contraction below (and
        // by deeper recursions), but the expand step needs
        // the sets as they are at this level.
        Map<Integer, Set<Integer>> cycleMembers = new HashMap<>();
        List<Integer> cycleIds = new ArrayList<>();
        for (int rep : cycle) {
            cycleMembers.put(rep, new TreeSet<>(members.get(rep)));
            for (int member : members.get(rep)) {
                cycleIds.add(nodes.get(member));
            }
        }
        cycleIds.sort(Integer::compareTo);
        int rep = cycle.stream().min(Integer::compareTo).orElseThrow();
        steps.add(arbStep(cycleIds, selected,
                "Cycle " + label(members, rep, nodes)
                        + " found \u2014 contract it into one node "
                        + "and recurse.",
                LINE_CYCLE, nodeDtos, edgeDtos, origEdges));

        // Contract the cycle into its smallest member.
        Set<Integer> merged = new TreeSet<>();
        for (int member : cycle) {
            merged.addAll(members.get(member));
        }
        members.put(rep, merged);
        List<Integer> newNodes = new ArrayList<>();
        for (int node : nodeList) {
            if (!cycleSet.contains(node)) {
                newNodes.add(node);
            }
        }
        newNodes.add(rep);
        List<int[]> newEdges = new ArrayList<>();
        for (int[] e : edgeList) {
            int uu = cycleSet.contains(e[0]) ? rep : e[0];
            int vv = cycleSet.contains(e[1]) ? rep : e[1];
            if (uu == vv) {
                continue;
            }
            if (cycleSet.contains(e[1])
                    && !cycleSet.contains(e[0])) {
                newEdges.add(new int[]{uu, vv,
                        e[2] - inEdge.get(e[1])[2], e[3]});
            } else {
                newEdges.add(new int[]{uu, vv, e[2], e[3]});
            }
        }
        List<Integer> sub = solve(newNodes, newEdges, rootSet,
                members, steps, nodeDtos, edgeDtos, origEdges, nodes);
        if (sub == null) {
            return null;
        }
        // Expand: the chosen edge entering the cycle stays;
        // the selected edge into that entered supernode is
        // dropped. The entering edge's original target may be
        // any member of a cycle supernode, so map it to its
        // representative at this level (the sim checks
        // "v in cyc_set" directly, which agrees whenever the
        // target is the representative itself — true on the
        // demo).
        Map<Integer, Integer> repOf = new HashMap<>();
        for (int repNode : cycle) {
            for (int member : cycleMembers.get(repNode)) {
                repOf.put(member, repNode);
            }
        }
        Integer entered = null;
        for (int i : sub) {
            int uPos = nodes.indexOf(origEdges.get(i)[0]);
            int vPos = nodes.indexOf(origEdges.get(i)[1]);
            if (repOf.containsKey(vPos)
                    && !repOf.containsKey(uPos)) {
                entered = repOf.get(vPos);
            }
        }
        List<Integer> result = new ArrayList<>(sub);
        for (int node : cycle) {
            if (entered == null || node != entered) {
                result.add(inEdge.get(node)[3]);
            }
        }
        List<Integer> assembled = new ArrayList<>(result);
        assembled.sort(Integer::compareTo);
        String drop = "";
        if (entered != null) {
            int[] dropped = inEdge.get(entered);
            drop = ": keep the edge entering at "
                    + label(members, entered, nodes) + ", drop "
                    + label(members, dropped[0], nodes) + "\u2192"
                    + label(members, entered, nodes);
        }
        steps.add(arbStep(List.of(), assembled,
                "Expand " + label(members, rep, nodes) + drop + ".",
                LINE_EXPAND, nodeDtos, edgeDtos, origEdges));
        return result;
    }

    /** Node label: the id, or {ids} for a contracted supernode. */
    private String label(Map<Integer, Set<Integer>> members, int rep,
                         List<Integer> nodes) {
        Set<Integer> set = members.get(rep);
        if (set.size() == 1) {
            return String.valueOf(nodes.get(rep));
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (int member : set) {
            if (!first) {
                sb.append(",");
            }
            sb.append(nodes.get(member));
            first = false;
        }
        return sb.append("}").toString();
    }

    /**
     * Valid directed edges in input order: [u, v, weight],
     * weight defaulting to 1 for 2-element edges (the
     * Kruskal parse rule). Self-loops are dropped.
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

    /** Circular layout: node i at angle 2*pi*i/n - pi/2 (GraphService). */
    private List<NodeDto> snapshotNodes(List<Integer> nodes) {
        List<NodeDto> dtos = new ArrayList<>();
        int n = nodes.size();
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n - Math.PI / 2;
            double x = 280 + 200 * Math.cos(angle);
            double y = 160 + 120 * Math.sin(angle);
            dtos.add(new NodeDto(nodes.get(i), nodes.get(i), x, y));
        }
        return dtos;
    }

    /** Directed edges with weight = w, in input order. */
    private List<EdgeDto> snapshotEdges(List<int[]> edges) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] e : edges) {
            dtos.add(new EdgeDto(e[0], e[1], e[2]));
        }
        return dtos;
    }

    /**
     * One Edmonds Step: data = [sum of the ORIGINAL weights
     * of the selected indices], mstEdges = the indices as
     * single-element lists.
     */
    private Step arbStep(List<Integer> highlight,
                         List<Integer> selected, String message,
                         int line, List<NodeDto> nodes,
                         List<EdgeDto> edges, List<int[]> origEdges) {
        int sum = 0;
        List<List<Integer>> mstEdges = new ArrayList<>();
        for (int i : selected) {
            sum += origEdges.get(i)[2];
            mstEdges.add(List.of(i));
        }
        Step step = new Step(List.of(sum), highlight, List.of(),
                List.of(), message, line, nodes, edges);
        step.setMstEdges(mstEdges);
        return step;
    }
}
