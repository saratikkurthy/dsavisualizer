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
 * Eulerian path (Phase 32, Graphs v4): Hierholzer's
 * algorithm for a trail that uses every edge exactly
 * once. An undirected graph has such a trail iff it is
 * connected (ignoring isolated vertices) and has 0 or 2
 * vertices of odd degree — 0 means the trail is a closed
 * circuit, 2 means it runs from one odd vertex to the
 * other. Hierholzer walks unused edges onto a stack;
 * when stuck, the top vertex is popped into the answer,
 * and the reversed pops form the trail.
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * full graph (circular layout; edges unweighted —
 * {@code weight} is null unless the input carried one).
 * Build (line 2, {@code data} = [0]; the message states
 * the degrees and that 0 or 2 odd-degree vertices means
 * a trail exists); one Step per traversed edge (line 3,
 * {@code data} = [traversed edge index],
 * {@code highlight} = [from, to], {@code sorted} = the
 * nodes currently on the stack, bottom to top); final
 * (line 0, {@code data} = the trail).</p>
 *
 * <p>Pinned rules (the sim's, {@code
 * ~/workspace/.tmp/p32-sim/sims_graphs.py}): adjacency
 * in input edge order (edge i=(u,v) appends (v,i) to
 * adj[u] and (u,i) to adj[v]); the walk always takes
 * the FIRST unused incident edge of the stack top. The
 * start vertex is the smallest odd-degree vertex, else
 * the smallest vertex; a caller-supplied start is used
 * only when it is a legal Hierholzer start (an
 * odd-degree vertex when odd vertices exist).</p>
 *
 * <p>Demo (undirected, unweighted), edges: 0-1, 1-2,
 * 2-0, 2-3, 3-4, 4-2. Degrees: 0:2, 1:2, 2:4, 3:2,
 * 4:2 — all even, so a circuit exists. Walk: 0-&gt;1
 * (e0), 1-&gt;2 (e1), 2-&gt;0 (e2), 2-&gt;3 (e3),
 * 3-&gt;4 (e4), 4-&gt;2 (e5); circuit (reversed pops)
 * [0, 1, 2, 3, 4, 2, 0]. Trace: 1 build + 6 traversals
 * + final = 8 steps.</p>
 *
 * <p>The controller validates the input (graphEdges
 * non-empty, node ids 0..9, connected ignoring isolated
 * vertices, odd-degree count in {0, 2}, a given start
 * in the graph); this method guards against bad input
 * anyway with a single "empty" Step.</p>
 */
@Service
public class EulerianService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_TRAVERSE = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Hierholzer's algorithm on the undirected edge list
     * ({@code [u, v]} pairs, an optional third element is
     * ignored). {@code start} may be null.
     */
    public List<Step> eulerian(List<List<Integer>> graphEdges,
                               Integer start) {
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
        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);
        if (start != null && !nodes.contains(start)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "The start node must be a node in "
                            + "the graph.",
                    LINE_FINAL, nodeDtos, edgeDtos));
            return steps;
        }
        int n = nodes.size();
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pos.put(nodes.get(i), i);
        }
        // Adjacency in input edge order: [otherPos, edgeIndex].
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            adj.add(new ArrayList<>());
        }
        int[] degree = new int[n];
        for (int i = 0; i < edges.size(); i++) {
            int u = pos.get(edges.get(i)[0]);
            int v = pos.get(edges.get(i)[1]);
            adj.get(u).add(new int[]{v, i});
            adj.get(v).add(new int[]{u, i});
            degree[u]++;
            degree[v]++;
        }
        // Connected (every node here has an edge, so plain
        // connectivity over the edge endpoints).
        Set<Integer> seen = new HashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        seen.add(0);
        queue.add(0);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int[] a : adj.get(u)) {
                if (seen.add(a[0])) {
                    queue.add(a[0]);
                }
            }
        }
        List<Integer> odd = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (degree[i] % 2 == 1) {
                odd.add(i);
            }
        }
        if (seen.size() != n || (odd.size() != 0 && odd.size() != 2)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "No Eulerian trail: the graph must "
                            + "be connected with 0 or 2 odd-degree "
                            + "vertices (found " + odd.size()
                            + " odd).",
                    LINE_FINAL, nodeDtos, edgeDtos));
            return steps;
        }
        // Start: smallest odd-degree vertex, else smallest
        // vertex; a given start wins when it is legal.
        int startPos = odd.isEmpty() ? 0 : odd.get(0);
        if (start != null) {
            int given = pos.get(start);
            if (odd.isEmpty() || odd.contains(given)) {
                startPos = given;
            }
        }
        StringBuilder degrees = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (degrees.length() > 0) {
                degrees.append(", ");
            }
            degrees.append(nodes.get(i)).append(":").append(degree[i]);
        }
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Degrees " + degrees + " \u2014 " + odd.size()
                        + " odd, so an Eulerian "
                        + (odd.isEmpty() ? "circuit" : "trail")
                        + " exists. Start at "
                        + nodes.get(startPos) + ".",
                LINE_BUILD, nodeDtos, edgeDtos));

        boolean[] used = new boolean[edges.size()];
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(startPos);
        List<Integer> circuit = new ArrayList<>();
        while (!stack.isEmpty()) {
            int u = stack.peek();
            int[] next = null;
            for (int[] a : adj.get(u)) {
                if (!used[a[1]]) {
                    next = a;
                    break;
                }
            }
            if (next == null) {
                circuit.add(stack.pop());
            } else {
                int v = next[0];
                used[next[1]] = true;
                stack.push(v);
                List<Integer> stackIds = new ArrayList<>();
                // ArrayDeque iterates head-first = top-first;
                // reverse for bottom-to-top.
                List<Integer> reversed = new ArrayList<>(stack);
                for (int i = reversed.size() - 1; i >= 0; i--) {
                    stackIds.add(nodes.get(reversed.get(i)));
                }
                steps.add(new Step(List.of(next[1]),
                        List.of(nodes.get(u), nodes.get(v)),
                        List.of(), stackIds,
                        "Traverse edge " + next[1] + ": "
                                + nodes.get(u) + " \u2192 "
                                + nodes.get(v) + ".",
                        LINE_TRAVERSE, nodeDtos, edgeDtos));
            }
        }
        List<Integer> trail = new ArrayList<>();
        for (int i = circuit.size() - 1; i >= 0; i--) {
            trail.add(nodes.get(circuit.get(i)));
        }
        StringBuilder trailText = new StringBuilder();
        for (int i = 0; i < trail.size(); i++) {
            if (i > 0) {
                trailText.append("\u2192");
            }
            trailText.append(trail.get(i));
        }
        steps.add(new Step(trail, List.of(), List.of(), List.of(),
                "Eulerian " + (odd.isEmpty() ? "circuit" : "trail")
                        + ": " + trailText + " (every edge used "
                        + "exactly once).",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /**
     * Valid undirected edges in input order: [u, v] pairs
     * (a third element, if present, is kept as the weight
     * for display but never used). Self-loops are dropped
     * (they would not change any degree parity).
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
                    ? pair.get(2) : -1;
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

    /** Edges in input order; weight only when the input carried one. */
    private List<EdgeDto> snapshotEdges(List<int[]> edges) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] e : edges) {
            dtos.add(e[2] < 0 ? new EdgeDto(e[0], e[1])
                    : new EdgeDto(e[0], e[1], e[2]));
        }
        return dtos;
    }
}
