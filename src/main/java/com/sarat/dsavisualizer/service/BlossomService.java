package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Edmonds' blossom maximum matching (Phase 33, Graphs
 * v5): maximum cardinality matching in a general
 * (non-bipartite) undirected graph. From each free
 * vertex, a BFS builds an alternating tree; an edge to
 * a free vertex augments the matching along the tree
 * path, and an edge to an even-level vertex of the same
 * tree closes an odd cycle — a blossom — which is
 * contracted into its base (the lowest common ancestor)
 * so the search can continue through it.
 *
 * <p>Step shape follows the graph conventions
 * (PushRelabelService): {@code nodes} / {@code edges}
 * are the full graph on every step (circular layout,
 * edges unweighted in input order), {@code data} is the
 * list of matched edge indices (input-edge order) after
 * each event. Build (line 2, {@code data} = []); each
 * augmentation is a line-3 Step ({@code highlight} =
 * [the free root the search started from]); each
 * blossom contraction is a line-4 Step ({@code data}
 * unchanged, {@code highlight} = the blossom members:
 * every vertex whose base is merged, plus the LCA
 * itself); the final Step (line 0) carries the final
 * matched edge indices and the matching size in its
 * message (the frontend derives the size from
 * {@code data.size()}).</p>
 *
 * <p>Pinned order (the trace depends on it — the sim's
 * rule, {@code ~/workspace/.tmp/p33-sim/sims_graphs.py},
 * cp-algorithms form): free vertices are tried in
 * ascending id order; adjacency is built by iterating
 * the input edge list in order (edge (u,v) appends v to
 * adj[u] and u to adj[v]). The implementation was
 * fuzz-verified against brute force on 300 random
 * graphs (300/300) before the build.</p>
 *
 * <p>Demo (undirected): a triangle 0-1-2 with a tail
 * 0-3-4-5 — edges (0,1),(1,2),(2,0),(0,3),(3,4),(4,5).
 * Trace: build + augment from 0 (matched [0]) +
 * contract the blossom {0,1,2} (base 2) + augment from
 * 2 (matched [1,3]) + augment from 4 (matched [1,3,5])
 * + final = 6 steps; matching size 3 (brute-force
 * verified).</p>
 *
 * <p>The controller validates the input (1..12 edges,
 * node ids 0..9, no self-loops, at least 2 distinct
 * nodes; weights ignored if sent); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class BlossomService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_AUGMENT = 3;
    private static final int LINE_CONTRACT = 4;
    private static final int LINE_FINAL = 0;

    /**
     * Runs Edmonds' blossom on the undirected edge list
     * ({@code [u, v]} pairs or {@code [u, v, weight]}
     * triples; weights are ignored).
     */
    public List<Step> blossom(List<List<Integer>> graphEdges) {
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
        int n = nodes.size();
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pos.put(nodes.get(i), i);
        }

        // Adjacency in input-edge order (positions).
        List<List<Integer>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            adj.add(new ArrayList<>());
        }
        for (int[] e : edges) {
            int u = pos.get(e[0]);
            int v = pos.get(e[1]);
            adj.get(u).add(v);
            adj.get(v).add(u);
        }

        BlossomRun run = new BlossomRun(n, adj);
        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(),
                "Find a maximum matching: grow alternating "
                        + "trees from each free vertex.",
                LINE_BUILD, nodeDtos, edgeDtos));
        for (int v = 0; v < n; v++) {
            if (run.match[v] == -1 && run.findPath(v, steps,
                    nodeDtos, edgeDtos, edges, pos, nodes)) {
                steps.add(new Step(matchedIndices(edges, pos,
                        run.match), List.of(nodes.get(v)),
                        List.of(), List.of(),
                        "Augmenting path from " + nodes.get(v)
                                + ": matching grows to "
                                + matchedIndices(edges, pos,
                                        run.match).size()
                                + " edges.",
                        LINE_AUGMENT, nodeDtos, edgeDtos));
            }
        }
        List<Integer> finalMatched =
                matchedIndices(edges, pos, run.match);
        steps.add(new Step(finalMatched, List.of(), List.of(),
                List.of(),
                "Maximum matching has " + finalMatched.size()
                        + " edges.",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /** Input-edge indices whose endpoints are matched to each other. */
    private List<Integer> matchedIndices(List<int[]> edges,
                                         Map<Integer, Integer> pos,
                                         int[] match) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            int u = pos.get(edges.get(i)[0]);
            int v = pos.get(edges.get(i)[1]);
            if (match[u] == v) {
                out.add(i);
            }
        }
        return out;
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

    /**
     * The mutable blossom state (cp-algorithms form): the
     * current matching plus the per-search BFS arrays
     * (parent, base, used, blossom marks).
     */
    private class BlossomRun {

        private final int n;
        private final List<List<Integer>> adj;
        private final int[] match;
        private int[] p;
        private int[] base;
        private boolean[] used;
        private boolean[] blossomMark;

        BlossomRun(int n, List<List<Integer>> adj) {
            this.n = n;
            this.adj = adj;
            this.match = new int[n];
            java.util.Arrays.fill(match, -1);
        }

        /** Lowest common ancestor of a and b in the alternating tree. */
        private int lca(int a, int b) {
            boolean[] usedLca = new boolean[n];
            while (true) {
                a = base[a];
                usedLca[a] = true;
                if (match[a] == -1) {
                    break;
                }
                a = p[match[a]];
            }
            while (true) {
                b = base[b];
                if (usedLca[b]) {
                    return b;
                }
                if (match[b] == -1) {
                    break;
                }
                b = p[match[b]];
            }
            return -1;
        }

        /**
         * Walks from v up to the blossom base b, marking
         * every base on the way and rewiring parents so the
         * contracted blossom can be traversed.
         */
        private void markPath(int v, int b, int child) {
            while (base[v] != b) {
                blossomMark[base[v]] = true;
                blossomMark[base[match[v]]] = true;
                p[v] = child;
                child = match[v];
                v = p[match[v]];
            }
        }

        /** Flips matched/unmatched along the tree path to finish. */
        private void augmentPath(int finish) {
            int cur = finish;
            while (cur != -1) {
                int prev = p[cur];
                int nxt = prev != -1 ? match[prev] : -1;
                match[cur] = prev;
                if (prev != -1) {
                    match[prev] = cur;
                }
                cur = nxt;
            }
        }

        /**
         * BFS alternating tree from root. Emits a contract
         * Step for every blossom found; returns true (after
         * augmenting) when a free vertex is reached.
         */
        private boolean findPath(int root, List<Step> steps,
                                 List<NodeDto> nodeDtos,
                                 List<EdgeDto> edgeDtos,
                                 List<int[]> edges,
                                 Map<Integer, Integer> pos,
                                 List<Integer> nodes) {
            used = new boolean[n];
            p = new int[n];
            java.util.Arrays.fill(p, -1);
            base = new int[n];
            for (int i = 0; i < n; i++) {
                base[i] = i;
            }
            Deque<Integer> q = new ArrayDeque<>();
            q.add(root);
            used[root] = true;
            while (!q.isEmpty()) {
                int v = q.poll();
                for (int to : adj.get(v)) {
                    if (base[v] == base[to] || match[v] == to) {
                        continue;
                    }
                    if (to == root || (match[to] != -1
                            && p[match[to]] != -1)) {
                        int cur = lca(v, to);
                        blossomMark = new boolean[n];
                        markPath(v, cur, to);
                        markPath(to, cur, v);
                        // Blossom members: every vertex whose
                        // base is merged, plus the LCA itself.
                        List<Integer> members = new ArrayList<>();
                        for (int i = 0; i < n; i++) {
                            if (blossomMark[base[i]] || i == cur) {
                                members.add(nodes.get(i));
                            }
                        }
                        for (int i = 0; i < n; i++) {
                            if (blossomMark[base[i]]) {
                                base[i] = cur;
                                if (!used[i]) {
                                    used[i] = true;
                                    q.add(i);
                                }
                            }
                        }
                        steps.add(new Step(matchedIndices(edges,
                                pos, match), members, List.of(),
                                List.of(),
                                "Odd cycle found: contract the "
                                        + "blossom " + members
                                        + " into base "
                                        + nodes.get(cur) + ".",
                                LINE_CONTRACT, nodeDtos, edgeDtos));
                    } else if (p[to] == -1) {
                        p[to] = v;
                        if (match[to] == -1) {
                            augmentPath(to);
                            return true;
                        }
                        int nxt = match[to];
                        used[nxt] = true;
                        q.add(nxt);
                    }
                }
            }
            return false;
        }
    }
}
