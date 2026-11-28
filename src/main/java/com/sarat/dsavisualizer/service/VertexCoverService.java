package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Minimum vertex cover, 2-approximation (Phase 33,
 * Graphs v5): the maximal-matching approximation. Scan
 * the edges in input order; whenever an edge has
 * neither endpoint covered yet, add BOTH endpoints to
 * the cover (they form part of a maximal matching).
 * Every edge ends up covered, and because the matching
 * edges are disjoint, any cover needs at least one
 * endpoint of each — so this cover is at most twice
 * the optimum.
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full graph on
 * every step (circular layout, edges unweighted in
 * input order), {@code data} is the cover so far
 * (sorted ascending). Build (line 2, {@code data} =
 * []); one line-3 Step per edge checked
 * ({@code highlight} = [u, v]; the message says whether
 * the edge was picked — both endpoints added — or was
 * already covered); final (line 0): the full cover.</p>
 *
 * <p>Demo: the path (0,1),(1,2),(2,3),(3,4). The
 * approximation picks edges (0,1) and (2,3), giving the
 * cover [0,1,2,3] (size 4); the optimal cover is [1,3]
 * (size 2) — the 2x bound is tight on this demo.
 * Trace: build + 4 edge checks + final = 6 steps.</p>
 *
 * <p>The controller validates the input (1..12 edges,
 * node ids 0..9, no self-loops); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class VertexCoverService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_EDGE = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Runs the maximal-matching 2-approximation on the
     * undirected edge list ({@code [u, v]} pairs or
     * {@code [u, v, weight]} triples; weights ignored).
     */
    public List<Step> vertexCover(List<List<Integer>> graphEdges) {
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

        Set<Integer> cover = new TreeSet<>();
        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(),
                "Cover every edge: scan the edges and take both "
                        + "endpoints of each uncovered one.",
                LINE_BUILD, nodeDtos, edgeDtos));
        for (int[] e : edges) {
            int u = e[0];
            int v = e[1];
            String message;
            if (!cover.contains(u) && !cover.contains(v)) {
                cover.add(u);
                cover.add(v);
                message = "Edge (" + u + "," + v + ") is uncovered: "
                        + "pick it, add both " + u + " and " + v
                        + " to the cover.";
            } else {
                message = "Edge (" + u + "," + v + ") is already "
                        + "covered: skip it.";
            }
            steps.add(new Step(new ArrayList<>(cover), List.of(u, v),
                    List.of(), List.of(), message, LINE_EDGE,
                    nodeDtos, edgeDtos));
        }
        steps.add(new Step(new ArrayList<>(cover), List.of(),
                List.of(), List.of(),
                "Vertex cover " + new ArrayList<>(cover)
                        + " (size " + cover.size()
                        + ", at most twice the optimum).",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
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
