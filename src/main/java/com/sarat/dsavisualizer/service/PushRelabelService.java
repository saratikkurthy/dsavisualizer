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
 * Push-Relabel max flow (Phase 32, Graphs v4): the
 * preflow-push algorithm. Every node carries a height;
 * the source starts at height n and its out-edges are
 * saturated, creating excess at its neighbours. A node
 * with excess pushes flow downhill to a neighbour one
 * level lower; when no downhill residual edge exists it
 * relabels (raises its height to one above its lowest
 * residual neighbour) and tries again. When no node but
 * the sink holds excess, the excess at the sink is the
 * max flow.
 *
 * <p>Step shape follows MaxFlowService/DinicService
 * conventions: {@code data} is the flow per edge in
 * input-edge order on EVERY step, {@code aux} is the
 * height per node in sorted-node order, {@code nodes} /
 * {@code edges} are the full graph (circular layout,
 * edges with weight = capacity). Build (line 2) shows
 * the flow right after saturating the source edges;
 * each push is a line-3 Step ({@code highlight} = [u, v]);
 * each relabel a line-4 Step ({@code highlight} = [u]);
 * the final Step (line 0) carries the final flow and
 * heights. Excess is not carried: the frontend computes
 * it from {@code data} (inflow - outflow per node);
 * messages state the push amount and the resulting
 * excess, or the old -&gt; new height.</p>
 *
 * <p>Pinned order (the trace depends on it — the sim's
 * rule, {@code ~/workspace/.tmp/p32-sim/sims_graphs.py}):
 * FIFO discharge. Adjacency is built by iterating the
 * input edge list in order: edge i=(u,v,c) appends
 * (i, v, forward) to adj[u] and (i, u, reverse) to
 * adj[v]. The active queue starts with the nodes holding
 * excess (excluding source/sink) in ascending id order.
 * Discharge scans adj[u] from the start, pushes along
 * the first residual edge with h[u] == h[v] + 1, then
 * RESTARTS the scan from the beginning. Neighbours that
 * gain excess are enqueued (if not already queued, not
 * source/sink).</p>
 *
 * <p>Demo (directed), source 0, sink 5, the Dinic
 * network: 0-&gt;1:10, 0-&gt;2:10, 1-&gt;2:2, 1-&gt;3:4,
 * 1-&gt;4:8, 2-&gt;4:9, 3-&gt;5:10, 4-&gt;3:6, 4-&gt;5:10.
 * Max flow 19. Trace: 1 build + 12 pushes + 8 relabels
 * + final = 22 steps. Final flow per edge (input
 * order): [10, 9, 0, 4, 6, 9, 9, 5, 10]; final heights
 * [6, 3, 7, 1, 2, 0].</p>
 *
 * <p>The controller validates the input (2..12 edges,
 * capacity 1..99, node ids 0..9, source/sink present,
 * distinct and in the graph — the same bounds as
 * validateMaxFlow); this method guards against bad input
 * anyway with a single "empty" Step.</p>
 */
@Service
public class PushRelabelService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_PUSH = 3;
    private static final int LINE_RELABEL = 4;
    private static final int LINE_FINAL = 0;

    /**
     * Runs push-relabel on the directed edge list
     * ({@code [u, v, capacity]} triples) from {@code start}
     * to {@code target}.
     */
    public List<Step> pushRelabel(List<List<Integer>> graphEdges,
                                  Integer start, Integer target) {
        List<Step> steps = new ArrayList<>();
        List<int[]> edges = parseEdges(graphEdges);
        if (edges.isEmpty() || start == null || target == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "A graph with a source and a sink "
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
        if (!nodes.contains(start) || !nodes.contains(target)) {
            steps.add(new Step(zeroFlow(edges), List.of(), List.of(),
                    List.of(), "Source and sink must be nodes in "
                            + "the graph.",
                    LINE_FINAL, snapshotNodes(nodes),
                    snapshotEdges(edges)));
            return steps;
        }
        List<NodeDto> nodeDtos = snapshotNodes(nodes);
        List<EdgeDto> edgeDtos = snapshotEdges(edges);
        int n = nodes.size();
        Map<Integer, Integer> pos = new HashMap<>();
        for (int i = 0; i < n; i++) {
            pos.put(nodes.get(i), i);
        }
        int s = pos.get(start);
        int t = pos.get(target);

        // Adjacency in input-edge order: per node a list of
        // [edgeIndex, otherNodePos, sign] (+1 forward, -1
        // reverse).
        List<List<int[]>> adj = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            adj.add(new ArrayList<>());
        }
        for (int i = 0; i < edges.size(); i++) {
            int u = pos.get(edges.get(i)[0]);
            int v = pos.get(edges.get(i)[1]);
            adj.get(u).add(new int[]{i, v, 1});
            adj.get(v).add(new int[]{i, u, -1});
        }

        int[] flow = new int[edges.size()];
        int[] height = new int[n];
        int[] excess = new int[n];
        height[s] = n;
        // Saturate every out-edge of the source.
        for (int i = 0; i < edges.size(); i++) {
            if (pos.get(edges.get(i)[0]) == s) {
                int c = edges.get(i)[2];
                int v = pos.get(edges.get(i)[1]);
                flow[i] = c;
                excess[v] += c;
                excess[s] -= c;
            }
        }
        steps.add(flowStep(List.of(),
                "Initialize: height of source " + start + " = " + n
                        + "; saturate its out-edges.",
                LINE_BUILD, nodeDtos, edgeDtos, flow, height));

        Deque<Integer> active = new ArrayDeque<>();
        boolean[] inQueue = new boolean[n];
        for (int v = 0; v < n; v++) {
            if (v != s && v != t && excess[v] > 0) {
                active.add(v);
                inQueue[v] = true;
            }
        }
        while (!active.isEmpty()) {
            int u = active.poll();
            inQueue[u] = false;
            // Discharge u: push downhill, restarting the scan
            // after every push; relabel when stuck.
            while (excess[u] > 0) {
                boolean pushed = false;
                for (int[] a : adj.get(u)) {
                    int i = a[0];
                    int v = a[1];
                    int sign = a[2];
                    int residual = sign > 0
                            ? edges.get(i)[2] - flow[i] : flow[i];
                    if (residual > 0 && height[u] == height[v] + 1) {
                        int amount = Math.min(excess[u], residual);
                        if (sign > 0) {
                            flow[i] += amount;
                        } else {
                            flow[i] -= amount;
                        }
                        excess[u] -= amount;
                        excess[v] += amount;
                        steps.add(flowStep(
                                List.of(nodes.get(u), nodes.get(v)),
                                "Push " + amount + " from "
                                        + nodes.get(u) + " to "
                                        + nodes.get(v) + " (excess of "
                                        + nodes.get(v) + " now "
                                        + excess[v] + ").",
                                LINE_PUSH, nodeDtos, edgeDtos,
                                flow, height));
                        enqueue(active, inQueue, v, s, t, excess);
                        pushed = true;
                        break;
                    }
                }
                if (!pushed) {
                    int minHeight = Integer.MAX_VALUE;
                    for (int[] a : adj.get(u)) {
                        int i = a[0];
                        int v = a[1];
                        int residual = a[2] > 0
                                ? edges.get(i)[2] - flow[i] : flow[i];
                        if (residual > 0) {
                            minHeight = Math.min(minHeight, height[v]);
                        }
                    }
                    if (minHeight == Integer.MAX_VALUE) {
                        break;
                    }
                    int old = height[u];
                    height[u] = minHeight + 1;
                    steps.add(flowStep(List.of(nodes.get(u)),
                            "Relabel " + nodes.get(u) + ": height "
                                    + old + " \u2192 " + height[u] + ".",
                            LINE_RELABEL, nodeDtos, edgeDtos,
                            flow, height));
                }
            }
            enqueue(active, inQueue, u, s, t, excess);
        }
        steps.add(flowStep(List.of(),
                "Push-Relabel max flow = " + excess[t]
                        + " (no active nodes left).",
                LINE_FINAL, nodeDtos, edgeDtos, flow, height));
        return steps;
    }

    /** Enqueues v when it holds excess and is not queued/s/t. */
    private void enqueue(Deque<Integer> active, boolean[] inQueue,
                         int v, int s, int t, int[] excess) {
        if (v != s && v != t && excess[v] > 0 && !inQueue[v]) {
            active.add(v);
            inQueue[v] = true;
        }
    }

    /** Valid triples only: [u, v, capacity], no self-loops. */
    private List<int[]> parseEdges(List<List<Integer>> graphEdges) {
        List<int[]> edges = new ArrayList<>();
        if (graphEdges == null) {
            return edges;
        }
        for (List<Integer> pair : graphEdges) {
            if (pair == null || pair.size() != 3) {
                continue;
            }
            Integer u = pair.get(0);
            Integer v = pair.get(1);
            Integer c = pair.get(2);
            if (u == null || v == null || c == null || u.equals(v)) {
                continue;
            }
            edges.add(new int[]{u, v, c});
        }
        return edges;
    }

    /** Zero flow per edge (input order). */
    private List<Integer> zeroFlow(List<int[]> edges) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < edges.size(); i++) {
            out.add(0);
        }
        return out;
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

    /** Directed edges with weight = capacity, in input order. */
    private List<EdgeDto> snapshotEdges(List<int[]> edges) {
        List<EdgeDto> dtos = new ArrayList<>();
        for (int[] e : edges) {
            dtos.add(new EdgeDto(e[0], e[1], e[2]));
        }
        return dtos;
    }

    /**
     * One push-relabel Step: flow in data (input order),
     * heights in aux (sorted-node order).
     */
    private Step flowStep(List<Integer> highlight, String message,
                          int line, List<NodeDto> nodes,
                          List<EdgeDto> edges, int[] flow,
                          int[] height) {
        List<Integer> flowList = new ArrayList<>();
        for (int f : flow) {
            flowList.add(f);
        }
        List<Integer> heightList = new ArrayList<>();
        for (int h : height) {
            heightList.add(h);
        }
        Step step = new Step(flowList, highlight, List.of(),
                List.of(), message, line, nodes, edges);
        step.setAux(heightList);
        return step;
    }
}
