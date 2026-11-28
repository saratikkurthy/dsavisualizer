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
 * Maximum clique via Bron-Kerbosch (Phase 33, Graphs
 * v5): the plain recursive enumeration (no pivot).
 * BK(R, P, X) keeps R = the clique built so far, P =
 * candidates that can still extend it, X = vertices
 * already processed at this level. When P and X are
 * both empty, R is a maximal clique; the largest one
 * seen is the answer. Candidates of P are tried in
 * ascending id order; after each child call the vertex
 * moves from P to X.
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full graph on
 * every step (circular layout, edges unweighted in
 * input order). Build (line 2): {@code data} = [] (R),
 * {@code aux} = all nodes (P), {@code highlight} = []
 * (X). One line-3 Step per recursive call:
 * {@code data} = R, {@code aux} = P, {@code highlight}
 * = X (all sorted ascending). Final (line 0):
 * {@code data} = the maximum clique.</p>
 *
 * <p>Demo: K4 on {0,1,2,3} plus pendants (3,4),(4,5) —
 * edges (0,1),(0,2),(0,3),(1,2),(1,3),(2,3),(3,4),
 * (4,5). Trace: build + 20 calls + final = 22 steps;
 * maximum clique [0,1,2,3] (brute-force verified; the
 * 20 (R,P,X) calls are pinned in the sim,
 * {@code ~/workspace/.tmp/p33-sim/sims_graphs.py}).</p>
 *
 * <p>The controller validates the input (1..15 edges,
 * node ids 0..7 — at most 8 nodes, Bron-Kerbosch is
 * exponential — no self-loops); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class MaxCliqueService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CALL = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Runs plain Bron-Kerbosch on the undirected edge
     * list ({@code [u, v]} pairs or {@code [u, v, weight]}
     * triples; weights are ignored).
     */
    public List<Step> maxClique(List<List<Integer>> graphEdges) {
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

        // Adjacency as sorted sets (node ids, not positions).
        java.util.Map<Integer, Set<Integer>> adj = new java.util.HashMap<>();
        for (int v : nodes) {
            adj.put(v, new TreeSet<>());
        }
        for (int[] e : edges) {
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }

        Step build = new Step(List.of(), List.of(), List.of(),
                List.of(),
                "Find the largest clique: Bron-Kerbosch over "
                        + nodes.size() + " nodes.",
                LINE_BUILD, nodeDtos, edgeDtos);
        build.setAux(new ArrayList<>(nodes));
        steps.add(build);

        List<Integer> best = new ArrayList<>();
        bronKerbosch(new TreeSet<>(), new TreeSet<>(nodes),
                new TreeSet<>(), adj, best, steps, nodeDtos, edgeDtos);
        steps.add(new Step(new ArrayList<>(best), List.of(),
                List.of(), List.of(),
                "Maximum clique is " + best + " (size "
                        + best.size() + ").",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /**
     * One Bron-Kerbosch call. Emits its Step on entry,
     * then recurses over the candidates of P in ascending
     * order, moving each tried vertex from P to X.
     */
    private void bronKerbosch(Set<Integer> r, Set<Integer> p,
                              Set<Integer> x,
                              java.util.Map<Integer, Set<Integer>> adj,
                              List<Integer> best, List<Step> steps,
                              List<NodeDto> nodeDtos,
                              List<EdgeDto> edgeDtos) {
        List<Integer> rList = new ArrayList<>(r);
        List<Integer> pList = new ArrayList<>(p);
        List<Integer> xList = new ArrayList<>(x);
        boolean maximal = p.isEmpty() && x.isEmpty();
        String message;
        if (maximal) {
            message = "P and X are empty: " + rList
                    + " is a maximal clique.";
        } else {
            message = "BK(R=" + rList + ", P=" + pList + ", X="
                    + xList + ").";
        }
        Step step = new Step(rList, xList, List.of(), List.of(),
                message, LINE_CALL, nodeDtos, edgeDtos);
        step.setAux(pList);
        steps.add(step);
        if (maximal) {
            if (r.size() > best.size()) {
                best.clear();
                best.addAll(r);
            }
            return;
        }
        for (int v : new ArrayList<>(p)) {
            Set<Integer> newR = new TreeSet<>(r);
            newR.add(v);
            Set<Integer> newP = new TreeSet<>(p);
            newP.retainAll(adj.get(v));
            Set<Integer> newX = new TreeSet<>(x);
            newX.retainAll(adj.get(v));
            bronKerbosch(newR, newP, newX, adj, best, steps,
                    nodeDtos, edgeDtos);
            p.remove(v);
            x.add(v);
        }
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
