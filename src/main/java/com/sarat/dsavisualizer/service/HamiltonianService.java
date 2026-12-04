package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Hamiltonian cycle (Phase 34, Graphs v6): backtracking
 * search for a cycle that visits every vertex exactly
 * once and returns to the start. The search starts at
 * node 0 and tries neighbours in ascending id order;
 * when the path covers all vertices it succeeds iff
 * the last vertex is adjacent to 0. Every placement and
 * every backtrack is one Step, so the trace shows the
 * search tree being explored and pruned.
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full graph on
 * every step (circular layout, edges unweighted in
 * input order). Build (line 2): {@code data} = []. One
 * line-3 Step per placement: {@code data} = the path
 * so far, {@code highlight} = [placed vertex]. One
 * line-4 Step per backtrack: {@code data} = the path
 * after the pop, {@code highlight} = [removed vertex].
 * Final (line 0): {@code data} = the cycle (path +
 * [0]), or [] when no Hamiltonian cycle exists.</p>
 *
 * <p>Demo edges (0,1),(0,2),(1,3),(2,3),(3,4),(1,4).
 * Events: place [0], [0,1], [0,1,3], [0,1,3,2];
 * backtrack to [0,1,3] (removed 2); place [0,1,3,4];
 * backtrack to [0,1,3] (removed 4); backtrack to [0,1]
 * (removed 3); place [0,1,4], [0,1,4,3], [0,1,4,3,2];
 * final cycle [0,1,4,3,2,0]. Trace: build + 11 events
 * + final = 13 steps.</p>
 *
 * <p>The controller validates the input (3..7 nodes,
 * ids 0..6, node 0 present, no self-loops); this
 * method guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class HamiltonianService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_PLACE = 3;
    private static final int LINE_BACKTRACK = 4;
    private static final int LINE_FINAL = 0;

    /**
     * Searches the undirected edge list for a Hamiltonian
     * cycle starting at node 0.
     */
    public List<Step> hamiltonian(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        Set<Integer> nodeSet = new TreeSet<>();
        for (int[] e : edges) {
            nodeSet.add(e[0]);
            nodeSet.add(e[1]);
        }
        if (edges.isEmpty() || nodeSet.size() < 3
                || nodeSet.size() > 7 || !nodeSet.contains(0)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Hamiltonian cycle needs a graph "
                            + "of 3..7 nodes including node 0.",
                    LINE_FINAL));
            return steps;
        }
        List<Integer> nodes = new ArrayList<>(nodeSet);
        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);

        // Adjacency per node id, neighbours ascending.
        Map<Integer, List<Integer>> adj = new HashMap<>();
        for (int v : nodes) {
            adj.put(v, new ArrayList<>());
        }
        for (int[] e : edges) {
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }
        for (List<Integer> neighbours : adj.values()) {
            neighbours.sort(Integer::compareTo);
        }

        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(), "Find a cycle through all "
                        + nodes.size() + " vertices, starting "
                        + "at 0.",
                LINE_BUILD, nodeDtos, edgeDtos));
        List<Integer> path = new ArrayList<>();
        Set<Integer> used = new HashSet<>();
        path.add(0);
        used.add(0);
        steps.add(new Step(new ArrayList<>(path), List.of(0),
                List.of(), List.of(), "Place 0: path " + path + ".",
                LINE_PLACE, nodeDtos, edgeDtos));
        boolean found = search(adj, nodes.size(), path, used,
                steps, nodeDtos, edgeDtos);
        if (found) {
            List<Integer> cycle = new ArrayList<>(path);
            cycle.add(0);
            steps.add(new Step(cycle, List.of(), List.of(),
                    List.of(), "Hamiltonian cycle: " + cycle + ".",
                    LINE_FINAL, nodeDtos, edgeDtos));
        } else {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "No Hamiltonian cycle exists.",
                    LINE_FINAL, nodeDtos, edgeDtos));
        }
        return steps;
    }

    /**
     * Backtracking search: extends the path one vertex
     * at a time, emitting a Step per placement and per
     * backtrack. Returns true when the path covers all
     * vertices and the last one is adjacent to 0.
     */
    private boolean search(Map<Integer, List<Integer>> adj, int n,
                           List<Integer> path, Set<Integer> used,
                           List<Step> steps, List<NodeDto> nodeDtos,
                           List<EdgeDto> edgeDtos) {
        if (path.size() == n) {
            return adj.get(path.get(path.size() - 1)).contains(0);
        }
        for (int w : adj.get(path.get(path.size() - 1))) {
            if (!used.contains(w)) {
                path.add(w);
                used.add(w);
                steps.add(new Step(new ArrayList<>(path), List.of(w),
                        List.of(), List.of(),
                        "Place " + w + ": path " + path + ".",
                        LINE_PLACE, nodeDtos, edgeDtos));
                if (search(adj, n, path, used, steps, nodeDtos,
                        edgeDtos)) {
                    return true;
                }
                path.remove(path.size() - 1);
                used.remove(w);
                steps.add(new Step(new ArrayList<>(path), List.of(w),
                        List.of(), List.of(),
                        "Backtrack: remove " + w + ", path is "
                                + path + ".",
                        LINE_BACKTRACK, nodeDtos, edgeDtos));
            }
        }
        return false;
    }

    /** Valid pairs/triples only: [u, v] or [u, v, w], no self-loops. */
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
            edges.add(new int[]{u, v});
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

    /** Undirected edges, unweighted, in input order. */
    private List<EdgeDto> snapshotEdges(List<int[]> edges) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] e : edges) {
            dtos.add(new EdgeDto(e[0], e[1]));
        }
        return dtos;
    }
}
