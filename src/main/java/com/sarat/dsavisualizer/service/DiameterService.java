package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Tree diameter (Phase 32, Tree Queries): the longest
 * path between any two nodes, found with two BFS
 * passes. BFS from the root finds a farthest node A
 * (one end of a diameter); BFS from A finds a farthest
 * node B; dist(B) is the diameter and the BFS parent
 * pointers give the path. The tree is rooted at 0;
 * construction and layout come from TreeQuerySupport
 * (BFS parent/depth, leaf-slot x, y = depth).
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * tree (NodeDto value = node id, label = id). Build
 * (line 2, {@code data} = [0]); one Step per BFS visit
 * (line 3, {@code highlight} = [node], {@code sorted}
 * = [visited this phase], {@code data} = [distance
 * from the phase source]) — the last phase-1 visit
 * names A and the phase switch; final (line 0,
 * {@code data} = the diameter path, {@code highlight}
 * = [A, B], {@code sorted} = the path nodes).</p>
 *
 * <p>Pinned tie-break: the farthest node is the FIRST
 * max-distance node in BFS visit order (adjacency
 * ascending, the sim's rule, {@code
 * ~/workspace/.tmp/p32-sim/sims_trees.py}).</p>
 *
 * <p>Demo tree (all four tree modules): edges (0,1),
 * (0,2), (1,3), (1,4), (2,5), (2,6), (4,7); root 0.
 * BFS-1 visits [0,1,2,3,4,5,6,7], farthest A = 7;
 * BFS-2 visits [7,4,1,0,3,2,5,6], farthest B = 5.
 * Diameter 5, path [7,4,1,0,2,5]. Trace: 1 build + 8
 * + 8 visits + final = 18 steps.</p>
 *
 * <p>The controller validates the input (the edges
 * form a tree); this method guards against bad input
 * anyway with a single "empty" Step.</p>
 */
@Service
public class DiameterService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_VISIT = 3;
    private static final int LINE_FINAL = 0;

    /** Diameter of the tree in {@code graphEdges} (root 0). */
    public List<Step> diameter(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        TreeQuerySupport.TreeData tree = TreeQuerySupport.build(
                graphEdges);
        if (tree == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Diameter needs a tree (edges "
                            + "forming a tree rooted at 0).",
                    LINE_FINAL));
            return steps;
        }
        List<NodeDto> nodeDtos = TreeQuerySupport.snapshotNodes(
                tree, null);
        List<EdgeDto> edgeDtos = TreeQuerySupport.snapshotEdges(tree);
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Tree diameter: BFS from the root to find one "
                        + "end, then BFS again from there.",
                LINE_BUILD, nodeDtos, edgeDtos));

        int[] dist1 = new int[tree.n];
        List<Integer> visits1 = bfs(tree, tree.root, dist1, null);
        int a = farthest(visits1, dist1);
        emitVisits(tree, visits1, dist1, tree.root, a,
                "Farthest from the root is " + tree.nodes.get(a)
                        + " (distance " + dist1[a] + ") \u2014 now "
                        + "BFS from " + tree.nodes.get(a) + ".",
                steps, nodeDtos, edgeDtos);

        int[] dist2 = new int[tree.n];
        int[] prev = new int[tree.n];
        List<Integer> visits2 = bfs(tree, a, dist2, prev);
        int b = farthest(visits2, dist2);
        emitVisits(tree, visits2, dist2, a, b,
                "Farthest from " + tree.nodes.get(a) + " is "
                        + tree.nodes.get(b) + " (distance "
                        + dist2[b] + ") \u2014 that is the diameter.",
                steps, nodeDtos, edgeDtos);

        List<Integer> pathPos = new ArrayList<>();
        int x = b;
        while (true) {
            pathPos.add(x);
            if (x == a) {
                break;
            }
            x = prev[x];
        }
        List<Integer> path = new ArrayList<>();
        for (int i = pathPos.size() - 1; i >= 0; i--) {
            path.add(tree.nodes.get(pathPos.get(i)));
        }
        StringBuilder pathText = new StringBuilder();
        for (int i = 0; i < path.size(); i++) {
            if (i > 0) {
                pathText.append("\u2192");
            }
            pathText.append(path.get(i));
        }
        steps.add(new Step(path,
                List.of(tree.nodes.get(a), tree.nodes.get(b)),
                List.of(), new ArrayList<>(path),
                "Diameter = " + dist2[b] + ": " + pathText + ".",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /** BFS visit order from src; fills dist (and prev when given). */
    private List<Integer> bfs(TreeQuerySupport.TreeData tree, int src,
                              int[] dist, int[] prev) {
        for (int i = 0; i < tree.n; i++) {
            dist[i] = -1;
            if (prev != null) {
                prev[i] = -1;
            }
        }
        dist[src] = 0;
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(src);
        List<Integer> visits = new ArrayList<>();
        while (!queue.isEmpty()) {
            int u = queue.poll();
            visits.add(u);
            for (int w : tree.adj.get(u)) {
                if (dist[w] == -1) {
                    dist[w] = dist[u] + 1;
                    if (prev != null) {
                        prev[w] = u;
                    }
                    queue.add(w);
                }
            }
        }
        return visits;
    }

    /** First max-distance node in BFS visit order. */
    private int farthest(List<Integer> visits, int[] dist) {
        int max = 0;
        for (int d : dist) {
            max = Math.max(max, d);
        }
        for (int v : visits) {
            if (dist[v] == max) {
                return v;
            }
        }
        return visits.get(0);
    }

    /** Emits one visit Step per BFS visit; the last carries the note. */
    private void emitVisits(TreeQuerySupport.TreeData tree,
                            List<Integer> visits, int[] dist,
                            int src, int far, String lastNote,
                            List<Step> steps, List<NodeDto> nodeDtos,
                            List<EdgeDto> edgeDtos) {
        List<Integer> visited = new ArrayList<>();
        for (int i = 0; i < visits.size(); i++) {
            int u = visits.get(i);
            visited.add(tree.nodes.get(u));
            String message = "BFS from " + tree.nodes.get(src)
                    + " visits " + tree.nodes.get(u)
                    + " (distance " + dist[u] + ").";
            if (i == visits.size() - 1) {
                message += " " + lastNote;
            }
            steps.add(new Step(List.of(dist[u]),
                    List.of(tree.nodes.get(u)), List.of(),
                    new ArrayList<>(visited), message,
                    LINE_VISIT, nodeDtos, edgeDtos));
        }
    }
}
