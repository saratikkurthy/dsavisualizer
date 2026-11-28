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
 * Graph coloring by Welsh-Powell (Phase 33, Graphs
 * v5): order the vertices by descending degree (ties
 * by ascending id), then give each vertex the smallest
 * positive color none of its already-colored neighbours
 * uses. The result is a proper coloring (adjacent
 * vertices always differ); Welsh-Powell is a heuristic,
 * so the color count is an upper bound on the chromatic
 * number, not always the optimum.
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full graph on
 * every step (circular layout, edges unweighted in
 * input order), {@code data} is the color per node in
 * sorted-node order (0 = not colored yet), {@code aux}
 * is the Welsh-Powell order on every step (the
 * PushRelabelService aux convention). Build (line 2):
 * all zeros. One line-3 Step per vertex colored
 * ({@code highlight} = [v]). Final (line 0): the full
 * coloring.</p>
 *
 * <p>Demo: two triangles with a bridge — edges
 * (0,1),(1,2),(2,0),(3,4),(4,5),(5,3),(1,3).
 * Welsh-Powell order [1,3,0,2,4,5]; colors by node
 * [2,1,3,2,1,3] — 3 colors, proper (verified). Trace:
 * build + 6 colorings + final = 8 steps.</p>
 *
 * <p>The controller validates the input (1..12 edges,
 * node ids 0..9, no self-loops); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class GraphColoringService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_COLOR = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Runs Welsh-Powell on the undirected edge list
     * ({@code [u, v]} pairs or {@code [u, v, weight]}
     * triples; weights are ignored).
     */
    public List<Step> graphColoring(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        if (edges.isEmpty()) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "A graph with at least one edge "
                            + "is needed.",
                    LINE_FINAL));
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
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) {
            pos.put(nodes.get(i), i);
        }

        // Adjacency (node ids) for degrees and neighbour colors.
        Map<Integer, Set<Integer>> adj = new HashMap<>();
        for (int v : nodes) {
            adj.put(v, new HashSet<>());
        }
        for (int[] e : edges) {
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }

        // Welsh-Powell order: descending degree, ties by id.
        List<Integer> order = new ArrayList<>(nodes);
        order.sort((a, b) -> {
            int byDegree = Integer.compare(adj.get(b).size(),
                    adj.get(a).size());
            return byDegree != 0 ? byDegree : Integer.compare(a, b);
        });

        int[] color = new int[nodes.size()];
        steps.add(colorStep(List.of(), "Color the graph in "
                + "Welsh-Powell order " + order + " (descending "
                + "degree).", LINE_BUILD, nodeDtos, edgeDtos,
                color, order));
        int maxColor = 0;
        for (int v : order) {
            Set<Integer> used = new HashSet<>();
            for (int u : adj.get(v)) {
                int c = color[pos.get(u)];
                if (c != 0) {
                    used.add(c);
                }
            }
            int c = 1;
            while (used.contains(c)) {
                c++;
            }
            color[pos.get(v)] = c;
            maxColor = Math.max(maxColor, c);
            steps.add(colorStep(List.of(v),
                    "Color " + v + " with color " + c
                            + " (smallest not used by a neighbour).",
                    LINE_COLOR, nodeDtos, edgeDtos, color, order));
        }
        steps.add(colorStep(List.of(),
                "Proper coloring with " + maxColor + " colors.",
                LINE_FINAL, nodeDtos, edgeDtos, color, order));
        return steps;
    }

    /** One coloring Step: colors in data, the order in aux. */
    private Step colorStep(List<Integer> highlight, String message,
                           int line, List<NodeDto> nodes,
                           List<EdgeDto> edges, int[] color,
                           List<Integer> order) {
        List<Integer> colorList = new ArrayList<>();
        for (int c : color) {
            colorList.add(c);
        }
        Step step = new Step(colorList, highlight, List.of(),
                List.of(), message, line, nodes, edges);
        step.setAux(new ArrayList<>(order));
        return step;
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
