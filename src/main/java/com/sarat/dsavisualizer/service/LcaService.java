package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Lowest common ancestor (Phase 32, Tree Queries):
 * mark every ancestor of a (including a) up to the
 * root, then climb from b (including b) until a marked
 * node — that node is the LCA. The tree is rooted at
 * 0; construction and layout come from
 * TreeQuerySupport (BFS parent/depth, leaf-slot x,
 * y = depth).
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * tree (NodeDto value = node id, label = id).
 * Build (line 2, {@code data} = [depth(a), depth(b)]);
 * one Step per marked ancestor (line 3,
 * {@code highlight} = [node], {@code sorted} = [marked
 * so far], {@code data} = [depth(node)]); one Step per
 * climb node (line 4, {@code highlight} = [node],
 * {@code sorted} = [all marked], {@code data} =
 * [depth(node)]); final (line 0, {@code highlight} =
 * [LCA], {@code data} = [LCA id, depth]).</p>
 *
 * <p>Demo tree (all four tree modules): edges (0,1),
 * (0,2), (1,3), (1,4), (2,5), (2,6), (4,7); root 0.
 * LCA(7, 3): marked ancestors of 7 are [7, 4, 1, 0];
 * the climb from 3 visits [3, 1]; LCA = 1. Trace: 1
 * build + 4 marks + 2 climbs + final = 8 steps.</p>
 *
 * <p>The controller validates the input (the edges
 * form a tree; start and target present and in the
 * tree); this method guards against bad input anyway
 * with a single "empty" Step.</p>
 */
@Service
public class LcaService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_MARK = 3;
    private static final int LINE_CLIMB = 4;
    private static final int LINE_FINAL = 0;

    /** LCA of {@code start} and {@code target} in the tree. */
    public List<Step> lca(List<List<Integer>> graphEdges,
                          Integer start, Integer target) {
        List<Step> steps = new ArrayList<>();
        TreeQuerySupport.TreeData tree = TreeQuerySupport.build(
                graphEdges);
        if (tree == null || start == null || target == null
                || !tree.pos.containsKey(start)
                || !tree.pos.containsKey(target)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "LCA needs a tree (rooted at 0) "
                            + "and two nodes in it.",
                    LINE_FINAL));
            return steps;
        }
        List<NodeDto> nodeDtos = TreeQuerySupport.snapshotNodes(
                tree, null);
        List<EdgeDto> edgeDtos = TreeQuerySupport.snapshotEdges(tree);
        int a = tree.pos.get(start);
        int b = tree.pos.get(target);
        steps.add(new Step(
                List.of(tree.depth[a], tree.depth[b]),
                List.of(start, target), List.of(), List.of(),
                "Find the lowest common ancestor of " + start
                        + " (depth " + tree.depth[a] + ") and "
                        + target + " (depth " + tree.depth[b] + ").",
                LINE_BUILD, nodeDtos, edgeDtos));
        List<Integer> marked = new ArrayList<>();
        int x = a;
        while (true) {
            marked.add(tree.nodes.get(x));
            steps.add(new Step(List.of(tree.depth[x]),
                    List.of(tree.nodes.get(x)), List.of(),
                    new ArrayList<>(marked),
                    "Mark ancestor " + tree.nodes.get(x) + " of "
                            + start + " (depth " + tree.depth[x]
                            + ").",
                    LINE_MARK, nodeDtos, edgeDtos));
            if (x == tree.root) {
                break;
            }
            x = tree.parent[x];
        }
        int y = b;
        while (!marked.contains(tree.nodes.get(y))) {
            steps.add(new Step(List.of(tree.depth[y]),
                    List.of(tree.nodes.get(y)), List.of(),
                    new ArrayList<>(marked),
                    "Climb from " + target + ": "
                            + tree.nodes.get(y) + " is not marked.",
                    LINE_CLIMB, nodeDtos, edgeDtos));
            y = tree.parent[y];
        }
        steps.add(new Step(List.of(tree.depth[y]),
                List.of(tree.nodes.get(y)), List.of(),
                new ArrayList<>(marked),
                tree.nodes.get(y) + " is marked \u2014 it is the "
                        + "lowest common ancestor.",
                LINE_CLIMB, nodeDtos, edgeDtos));
        steps.add(new Step(
                List.of(tree.nodes.get(y), tree.depth[y]),
                List.of(tree.nodes.get(y)), List.of(),
                new ArrayList<>(marked),
                "LCA(" + start + ", " + target + ") = "
                        + tree.nodes.get(y) + ".",
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }
}
