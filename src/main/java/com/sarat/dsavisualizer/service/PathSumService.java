package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Path-sum (Phase 32, Tree Queries): LeetCode 112 —
 * does a root-to-leaf path sum to the target? DFS
 * pre-order (children ascending) carrying the running
 * sum along the current root path; at a leaf, record
 * the path when the sum equals the target. The tree
 * is rooted at 0; construction and layout come from
 * TreeQuerySupport (BFS parent/depth, leaf-slot x,
 * y = depth). Node values come from {@code values},
 * indexed by dense position (sorted node-id order —
 * for the demo ids 0..7 that is "by node id").
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * tree (NodeDto value = the node value, label = id).
 * Build (line 2, {@code data} = [target]); one Step
 * per DFS visit (line 3, {@code highlight} = [node],
 * {@code data} = [running sum], {@code sorted} =
 * [nodes on the current path]); final (line 0,
 * {@code data} = the first found path, or [] when
 * none, {@code highlight} = that path; the message
 * states how many paths were found and names the
 * first).</p>
 *
 * <p>Demo tree (all four tree modules): edges (0,1),
 * (0,2), (1,3), (1,4), (2,5), (2,6), (4,7); values
 * [5,3,8,2,4,1,6,7] by node id; target 14. Visit
 * order (node, running sum): (0,5), (1,8), (3,10),
 * (4,12), (7,19), (2,13), (5,14), (6,19). Found:
 * [[0,2,5]] (5+8+1=14). Trace: 1 build + 8 visits +
 * final = 10 steps.</p>
 *
 * <p>The controller validates the input (the edges
 * form a tree; values length == node count; target
 * present); this method guards against bad input
 * anyway with a single "empty" Step.</p>
 */
@Service
public class PathSumService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_VISIT = 3;
    private static final int LINE_FINAL = 0;

    /** Root-to-leaf paths summing to {@code target}. */
    public List<Step> pathSum(List<List<Integer>> graphEdges,
                              List<Integer> values, Integer target) {
        List<Step> steps = new ArrayList<>();
        TreeQuerySupport.TreeData tree = TreeQuerySupport.build(
                graphEdges);
        if (tree == null || values == null
                || values.size() != tree.n || target == null
                || hasNull(values)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Path-sum needs a tree (rooted at "
                            + "0), one value per node and a target.",
                    LINE_FINAL));
            return steps;
        }
        List<NodeDto> nodeDtos = TreeQuerySupport.snapshotNodes(
                tree, values);
        List<EdgeDto> edgeDtos = TreeQuerySupport.snapshotEdges(tree);
        steps.add(new Step(List.of(target), List.of(), List.of(),
                List.of(),
                "Find root-to-leaf paths summing to " + target + ".",
                LINE_BUILD, nodeDtos, edgeDtos));
        List<List<Integer>> found = new ArrayList<>();
        dfs(tree, values, tree.root, 0, new ArrayList<>(), target,
                found, steps, nodeDtos, edgeDtos);
        List<Integer> first = found.isEmpty() ? List.of()
                : found.get(0);
        String message;
        if (found.isEmpty()) {
            message = "No root-to-leaf path sums to " + target + ".";
        } else {
            message = "Found " + found.size() + " path"
                    + (found.size() == 1 ? "" : "s") + " summing to "
                    + target + ": first is " + first + ".";
        }
        steps.add(new Step(new ArrayList<>(first),
                new ArrayList<>(first), List.of(),
                new ArrayList<>(first), message,
                LINE_FINAL, nodeDtos, edgeDtos));
        return steps;
    }

    /** True when the list holds a null (List.of rejects contains(null)). */
    private boolean hasNull(List<Integer> values) {
        for (Integer v : values) {
            if (v == null) {
                return true;
            }
        }
        return false;
    }

    /** Pre-order DFS carrying the running root-path sum. */
    private void dfs(TreeQuerySupport.TreeData tree,
                     List<Integer> values, int u, int run,
                     List<Integer> path, int target,
                     List<List<Integer>> found, List<Step> steps,
                     List<NodeDto> nodeDtos, List<EdgeDto> edgeDtos) {
        run += values.get(u);
        path.add(tree.nodes.get(u));
        boolean leaf = tree.children.get(u).isEmpty();
        boolean hit = leaf && run == target;
        steps.add(new Step(List.of(run),
                List.of(tree.nodes.get(u)), List.of(),
                new ArrayList<>(path),
                "Visit " + tree.nodes.get(u) + " (value "
                        + values.get(u) + "): running sum " + run
                        + (hit ? " \u2014 leaf, path sums to "
                                + target + "!" : "."),
                LINE_VISIT, nodeDtos, edgeDtos));
        if (hit) {
            found.add(new ArrayList<>(path));
        }
        for (int child : tree.children.get(u)) {
            dfs(tree, values, child, run, path, target, found,
                    steps, nodeDtos, edgeDtos);
        }
        path.remove(path.size() - 1);
    }
}
