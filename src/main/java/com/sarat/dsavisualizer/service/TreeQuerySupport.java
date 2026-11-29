package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;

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
 * Shared tree construction and layout for the Phase 32
 * tree-query services (LCA, diameter, path-sum,
 * subtree queries). Package-private helper, not a
 * Spring bean.
 *
 * <p>Input: {@code graphEdges} as undirected
 * parent-child pairs; the root is always node 0.
 * Construction is pinned: BFS from root 0 over
 * ascending adjacency gives parent[], depth[] and
 * children[] (ascending). Layout is pinned: x is the
 * leaf-slot layout — leaves take sequential slots in
 * DFS order (children ascending), an internal node's x
 * is the mean of its children's x; y = depth. All
 * arrays are indexed by dense position (sorted node-id
 * order); {@code nodes.get(i)} is the id at position
 * i.</p>
 *
 * <p>Validation: the edges must form a tree — 2..10
 * nodes, node ids 0..9, root 0 present, exactly n-1
 * edges, no self-loops or duplicates, connected.
 * Anything else returns null and the calling service
 * answers with its single "empty" Step.</p>
 */
final class TreeQuerySupport {

    private TreeQuerySupport() {
    }

    /** A validated tree in dense-position form. */
    static final class TreeData {
        List<Integer> nodes;
        int n;
        int root;
        Map<Integer, Integer> pos;
        int[] parent;
        int[] depth;
        List<List<Integer>> children;
        List<List<Integer>> adj;
        double[] x;
    }

    /** Builds the tree, or returns null when the edges are not a tree. */
    static TreeData build(List<List<Integer>> graphEdges) {
        if (graphEdges == null || graphEdges.isEmpty()) {
            return null;
        }
        List<int[]> edges = new ArrayList<>();
        Set<String> seenEdges = new HashSet<>();
        Set<Integer> nodeSet = new TreeSet<>();
        for (List<Integer> pair : graphEdges) {
            if (pair == null || (pair.size() != 2 && pair.size() != 3)) {
                return null;
            }
            Integer u = pair.get(0);
            Integer v = pair.get(1);
            if (u == null || v == null || u.equals(v)
                    || u < 0 || u > 9 || v < 0 || v > 9) {
                return null;
            }
            String key = Math.min(u, v) + ":" + Math.max(u, v);
            if (!seenEdges.add(key)) {
                return null;
            }
            edges.add(new int[]{u, v});
            nodeSet.add(u);
            nodeSet.add(v);
        }
        int n = nodeSet.size();
        if (n < 2 || n > 10 || edges.size() != n - 1
                || !nodeSet.contains(0)) {
            return null;
        }
        TreeData tree = new TreeData();
        tree.nodes = new ArrayList<>(nodeSet);
        tree.n = n;
        tree.pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            tree.pos.put(tree.nodes.get(i), i);
        }
        tree.root = tree.pos.get(0);
        tree.adj = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            tree.adj.add(new ArrayList<>());
        }
        for (int[] e : edges) {
            int u = tree.pos.get(e[0]);
            int v = tree.pos.get(e[1]);
            tree.adj.get(u).add(v);
            tree.adj.get(v).add(u);
        }
        for (List<Integer> nbrs : tree.adj) {
            nbrs.sort(Integer::compareTo);
        }
        // BFS from the root: parent, depth, children.
        tree.parent = new int[n];
        tree.depth = new int[n];
        tree.children = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            tree.parent[i] = -1;
            tree.children.add(new ArrayList<>());
        }
        tree.parent[tree.root] = tree.root;
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(tree.root);
        int reached = 0;
        while (!queue.isEmpty()) {
            int u = queue.poll();
            reached++;
            for (int w : tree.adj.get(u)) {
                if (tree.parent[w] == -1) {
                    tree.parent[w] = u;
                    tree.depth[w] = tree.depth[u] + 1;
                    tree.children.get(u).add(w);
                    queue.add(w);
                }
            }
        }
        if (reached != n) {
            return null;
        }
        for (List<Integer> kids : tree.children) {
            kids.sort(Integer::compareTo);
        }
        // Leaf-slot layout: leaves take sequential slots in
        // DFS order, internal x = mean of children x.
        tree.x = new double[n];
        int[] slot = {0};
        layout(tree, tree.root, slot);
        return tree;
    }

    /** Recursive leaf-slot layout (children ascending). */
    private static void layout(TreeData tree, int u, int[] slot) {
        if (tree.children.get(u).isEmpty()) {
            tree.x[u] = slot[0]++;
            return;
        }
        double sum = 0;
        for (int child : tree.children.get(u)) {
            layout(tree, child, slot);
            sum += tree.x[child];
        }
        tree.x[u] = sum / tree.children.get(u).size();
    }

    /**
     * NodeDtos for the tree: id, value (the node value
     * when {@code values} is given — indexed by dense
     * position — else the id), label = id, x, y = depth.
     */
    static List<NodeDto> snapshotNodes(TreeData tree,
                                       List<Integer> values) {
        List<NodeDto> dtos = new ArrayList<>();
        for (int i = 0; i < tree.n; i++) {
            int id = tree.nodes.get(i);
            int value = values == null ? id : values.get(i);
            NodeDto dto = new NodeDto(id, value, tree.x[i],
                    tree.depth[i]);
            dto.setLabel(String.valueOf(id));
            dtos.add(dto);
        }
        return dtos;
    }

    /** Parent-to-child EdgeDtos (parents ascending, children ascending). */
    static List<EdgeDto> snapshotEdges(TreeData tree) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int i = 0; i < tree.n; i++) {
            for (int child : tree.children.get(i)) {
                dtos.add(new EdgeDto(tree.nodes.get(i),
                        tree.nodes.get(child)));
            }
        }
        return dtos;
    }
}
