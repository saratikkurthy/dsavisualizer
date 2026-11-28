package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Subtree queries (Phase 32, Tree Queries): the sum
 * of every subtree, computed in one post-order DFS —
 * a node's subtree sum is its own value plus the sums
 * of its children, so it finalizes only after every
 * descendant. The tree is rooted at 0; construction
 * and layout come from TreeQuerySupport (BFS
 * parent/depth, leaf-slot x, y = depth). Node values
 * come from {@code values}, indexed by dense position
 * (sorted node-id order — for the demo ids 0..7 that
 * is "by node id").
 *
 * <p>Step shape: {@code nodes} / {@code edges} are the
 * tree (NodeDto value = the node value, label = id).
 * Build (line 2, {@code data} = [0]); one Step per
 * node as its sum finalizes, in post-order (line 3,
 * {@code highlight} = [node], {@code data} =
 * [subtree sum], {@code sorted} = [processed nodes so
 * far]); final (line 0, {@code data} = the flat
 * subtree sums in sorted node-id order).</p>
 *
 * <p>Demo tree (all four tree modules): edges (0,1),
 * (0,2), (1,3), (1,4), (2,5), (2,6), (4,7); values
 * [5,3,8,2,4,1,6,7] by node id. Post-order [3,7,4,1,
 * 5,6,2,0] with sums 2, 7, 11, 16, 1, 6, 15, 36.
 * Subtree sums by node id: [36,16,15,2,11,1,6,7].
 * Trace: 1 build + 8 process steps + final = 10
 * steps.</p>
 *
 * <p>The controller validates the input (the edges
 * form a tree; values length == node count); this
 * method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class SubtreeQueriesService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_PROCESS = 3;
    private static final int LINE_FINAL = 0;

    /** Subtree sums for the tree in {@code graphEdges} (root 0). */
    public List<Step> subtreeQueries(List<List<Integer>> graphEdges,
                                     List<Integer> values) {
        List<Step> steps = new ArrayList<>();
        TreeQuerySupport.TreeData tree = TreeQuerySupport.build(
                graphEdges);
        if (tree == null || values == null
                || values.size() != tree.n
                || hasNull(values)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Subtree queries need a tree "
                            + "(rooted at 0) and one value per node.",
                    LINE_FINAL));
            return steps;
        }
        List<NodeDto> nodeDtos = TreeQuerySupport.snapshotNodes(
                tree, values);
        List<EdgeDto> edgeDtos = TreeQuerySupport.snapshotEdges(tree);
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Compute every subtree sum in one post-order DFS.",
                LINE_BUILD, nodeDtos, edgeDtos));
        int[] sums = new int[tree.n];
        List<Integer> processed = new ArrayList<>();
        dfs(tree, values, tree.root, sums, processed, steps,
                nodeDtos, edgeDtos);
        List<Integer> flat = new ArrayList<>();
        for (int s : sums) {
            flat.add(s);
        }
        steps.add(new Step(flat, List.of(), List.of(),
                new ArrayList<>(processed),
                "Subtree sums by node: " + flat + ".",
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

    /** Post-order DFS; emits a Step as each subtree sum finalizes. */
    private int dfs(TreeQuerySupport.TreeData tree,
                    List<Integer> values, int u, int[] sums,
                    List<Integer> processed, List<Step> steps,
                    List<NodeDto> nodeDtos, List<EdgeDto> edgeDtos) {
        int sum = values.get(u);
        for (int child : tree.children.get(u)) {
            sum += dfs(tree, values, child, sums, processed, steps,
                    nodeDtos, edgeDtos);
        }
        sums[u] = sum;
        processed.add(tree.nodes.get(u));
        steps.add(new Step(List.of(sum),
                List.of(tree.nodes.get(u)), List.of(),
                new ArrayList<>(processed),
                "Subtree of " + tree.nodes.get(u) + " sums to "
                        + sum + ".",
                LINE_PROCESS, nodeDtos, edgeDtos));
        return sum;
    }
}
