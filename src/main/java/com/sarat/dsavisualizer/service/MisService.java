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
 * Maximum independent set on a tree (Phase 34, Graphs
 * v6): tree DP rooted at 0. For each node, include[v]
 * = 1 + sum of exclude[children] (take v, so no child
 * may be taken) and exclude[v] = sum of
 * max(include, exclude)[children] (skip v, each child
 * is free). Nodes are processed in post-order —
 * iterative DFS with a stack, neighbours pushed in
 * adjacency (input-edge) order, post-order = reversed
 * preorder — so every child is valued before its
 * parent. Reconstruction: take v iff its parent is not
 * taken and include[v] &gt;= exclude[v].
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full tree on
 * every step (circular layout, edges unweighted in
 * input order). Build (line 2): {@code data} = []. One
 * line-3 Step per node in post-order: {@code data} =
 * [v, includeVal, excludeVal], {@code highlight} =
 * [v]. Final (line 0): {@code data} = the chosen set
 * sorted ascending.</p>
 *
 * <p>Demo edges (0,1),(0,2),(1,3),(1,4),(2,5).
 * Post-order [3,4,1,5,2,0]. Values (include, exclude):
 * 3:(1,0), 4:(1,0), 1:(1,2), 5:(1,0), 2:(1,1),
 * 0:(4,3). Chosen [0,3,4,5], size 4. Trace: build + 6
 * nodes + final = 8 steps.</p>
 *
 * <p>The controller validates the input (edges form a
 * tree rooted at 0, 2..8 nodes); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class MisService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_NODE = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Runs the tree DP on the undirected edge list,
     * which must form a tree rooted at 0.
     */
    public List<Step> mis(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        Set<Integer> nodeSet = new TreeSet<>();
        for (int[] e : edges) {
            nodeSet.add(e[0]);
            nodeSet.add(e[1]);
        }
        List<Integer> nodes = new ArrayList<>(nodeSet);
        if (!isTree(edges, nodes)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Maximum independent set needs "
                            + "edges forming a tree rooted at 0 "
                            + "(2..8 nodes, connected, n-1 edges).",
                    LINE_FINAL));
            return steps;
        }
        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);

        // Adjacency in input-edge order (the sim's order).
        Map<Integer, List<Integer>> adj = new HashMap<>();
        for (int v : nodes) {
            adj.put(v, new ArrayList<>());
        }
        for (int[] e : edges) {
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }

        // Iterative DFS from the root: preorder with a
        // stack, post-order = reversed preorder.
        Map<Integer, Integer> parent = new HashMap<>();
        for (int v : nodes) {
            parent.put(v, -1);
        }
        List<Integer> preorder = new ArrayList<>();
        List<Integer> stack = new ArrayList<>();
        parent.put(0, 0);
        stack.add(0);
        while (!stack.isEmpty()) {
            int v = stack.remove(stack.size() - 1);
            preorder.add(v);
            for (int w : adj.get(v)) {
                if (parent.get(w) == -1) {
                    parent.put(w, v);
                    stack.add(w);
                }
            }
        }
        Map<Integer, List<Integer>> children = new HashMap<>();
        for (int v : nodes) {
            List<Integer> kids = new ArrayList<>();
            for (int w : adj.get(v)) {
                if (parent.get(w) == v) {
                    kids.add(w);
                }
            }
            children.put(v, kids);
        }
        List<Integer> postOrder = new ArrayList<>();
        for (int i = preorder.size() - 1; i >= 0; i--) {
            postOrder.add(preorder.get(i));
        }

        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(), "Tree DP from the leaves up: "
                        + "post-order " + postOrder + ".",
                LINE_BUILD, nodeDtos, edgeDtos));
        Map<Integer, Integer> include = new HashMap<>();
        Map<Integer, Integer> exclude = new HashMap<>();
        for (int v : postOrder) {
            int inc = 1;
            int exc = 0;
            for (int c : children.get(v)) {
                inc += exclude.get(c);
                exc += Math.max(include.get(c), exclude.get(c));
            }
            include.put(v, inc);
            exclude.put(v, exc);
            steps.add(new Step(List.of(v, inc, exc), List.of(v),
                    List.of(), List.of(),
                    "Node " + v + ": include = " + inc
                            + ", exclude = " + exc + ".",
                    LINE_NODE, nodeDtos, edgeDtos));
        }
        List<Integer> chosen = new ArrayList<>();
        pick(0, false, children, include, exclude, chosen);
        chosen.sort(Integer::compareTo);
        steps.add(new Step(chosen, List.of(), List.of(),
                List.of(), "Maximum independent set: " + chosen
                        + " (size " + chosen.size() + ").",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /** Reconstruction: take v iff parent not taken and inc >= exc. */
    private void pick(int v, boolean parentIncluded,
                      Map<Integer, List<Integer>> children,
                      Map<Integer, Integer> include,
                      Map<Integer, Integer> exclude,
                      List<Integer> chosen) {
        boolean take = !parentIncluded
                && include.get(v) >= exclude.get(v);
        if (take) {
            chosen.add(v);
        }
        for (int c : children.get(v)) {
            pick(c, take, children, include, exclude, chosen);
        }
    }

    /**
     * True when the edges form a tree rooted at 0:
     * 2..8 nodes including 0, exactly n-1 edges, no
     * duplicates, connected.
     */
    private boolean isTree(List<int[]> edges, List<Integer> nodes) {
        int n = nodes.size();
        if (n < 2 || n > 8 || edges.size() != n - 1
                || !nodes.contains(0)) {
            return false;
        }
        Set<String> seen = new HashSet<>();
        Map<Integer, List<Integer>> adj = new HashMap<>();
        for (int v : nodes) {
            adj.put(v, new ArrayList<>());
        }
        for (int[] e : edges) {
            String key = Math.min(e[0], e[1]) + ":"
                    + Math.max(e[0], e[1]);
            if (!seen.add(key)) {
                return false;
            }
            adj.get(e[0]).add(e[1]);
            adj.get(e[1]).add(e[0]);
        }
        Set<Integer> reached = new HashSet<>();
        List<Integer> queue = new ArrayList<>();
        reached.add(0);
        queue.add(0);
        while (!queue.isEmpty()) {
            int v = queue.remove(queue.size() - 1);
            for (int w : adj.get(v)) {
                if (reached.add(w)) {
                    queue.add(w);
                }
            }
        }
        return reached.size() == n;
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
