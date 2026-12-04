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
 * Dominating set, greedy (Phase 34, Graphs v6): a set
 * of vertices dominates the graph when every vertex is
 * either in the set or adjacent to one in it. The
 * greedy algorithm repeatedly picks the vertex that
 * covers the most still-uncovered vertices (itself
 * plus its neighbours), ties broken by ascending id,
 * until everything is covered. Greedy is an
 * approximation: the result is within a logarithmic
 * factor of the minimum dominating set.
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} / {@code edges} are the full graph on
 * every step (circular layout, edges unweighted in
 * input order). Build (line 2): {@code data} = []. One
 * line-3 Step per pick: {@code data} = the covered set
 * sorted ascending after the pick, {@code highlight} =
 * [picked]. Final (line 0): {@code data} = the
 * dominating set sorted ascending.</p>
 *
 * <p>Demo: the path (0,1),(1,2),(2,3),(3,4),(4,5),
 * (5,6). Picks [1,4,5]; covered snapshots [0,1,2] then
 * [0,1,2,3,4,5] then [0,1,2,3,4,5,6]. Trace: build +
 * 3 picks + final = 5 steps.</p>
 *
 * <p>The controller validates the input (2..8 nodes,
 * ids 0..7, no self-loops); this method guards against
 * bad input anyway with a single "empty" Step.</p>
 */
@Service
public class DominatingSetService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_PICK = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Greedily dominates the undirected edge list.
     */
    public List<Step> dominatingSet(List<List<Integer>> graphEdges) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        Set<Integer> nodeSet = new TreeSet<>();
        for (int[] e : edges) {
            nodeSet.add(e[0]);
            nodeSet.add(e[1]);
        }
        if (edges.isEmpty() || nodeSet.size() < 2
                || nodeSet.size() > 8) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Dominating set needs a graph "
                            + "of 2..8 nodes.",
                    LINE_FINAL));
            return steps;
        }
        List<Integer> nodes = new ArrayList<>(nodeSet);
        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);

        // Cover set of v = {v} plus its neighbours.
        Map<Integer, Set<Integer>> coverSets = new HashMap<>();
        for (int v : nodes) {
            Set<Integer> cover = new HashSet<>();
            cover.add(v);
            coverSets.put(v, cover);
        }
        for (int[] e : edges) {
            coverSets.get(e[0]).add(e[1]);
            coverSets.get(e[1]).add(e[0]);
        }

        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(), "Greedy dominating set on " + nodes.size()
                        + " vertices: pick whoever covers the "
                        + "most uncovered vertices.",
                LINE_BUILD, nodeDtos, edgeDtos));
        Set<Integer> covered = new HashSet<>();
        List<Integer> picks = new ArrayList<>();
        while (covered.size() < nodes.size()) {
            int best = -1;
            int bestGain = -1;
            for (int v : nodes) {
                int gain = 0;
                for (int w : coverSets.get(v)) {
                    if (!covered.contains(w)) {
                        gain++;
                    }
                }
                if (gain > bestGain) {
                    best = v;
                    bestGain = gain;
                }
            }
            picks.add(best);
            covered.addAll(coverSets.get(best));
            List<Integer> coveredSorted = new ArrayList<>(covered);
            coveredSorted.sort(Integer::compareTo);
            steps.add(new Step(coveredSorted, List.of(best),
                    List.of(), List.of(),
                    "Pick " + best + " (covers " + bestGain
                            + " new): covered " + coveredSorted + ".",
                    LINE_PICK, nodeDtos, edgeDtos));
        }
        List<Integer> dominating = new ArrayList<>(picks);
        dominating.sort(Integer::compareTo);
        steps.add(new Step(dominating, List.of(), List.of(),
                List.of(), "Dominating set: " + dominating
                        + " (size " + dominating.size() + ").",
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
