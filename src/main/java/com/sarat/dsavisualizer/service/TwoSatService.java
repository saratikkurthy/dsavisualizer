package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.EdgeDto;
import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 2-SAT (Phase 34, Graphs v6): decide satisfiability of
 * a 2-CNF formula with the implication graph. Variable i
 * (0-based) gets two literal nodes \u2014 false = 2i, true =
 * 2i+1, negation = v^1. Each clause (a OR b) adds the
 * implications \u00ACa \u2192 b and \u00ACb \u2192 a. Kosaraju's algorithm
 * finds the strongly connected components: the formula
 * is unsatisfiable iff some variable and its negation
 * share a component; otherwise variable i is true iff
 * comp[true] &gt; comp[false] in Kosaraju's second-pass
 * order (the later component wins).
 *
 * <p>Step shape follows the graph conventions:
 * {@code nodes} are the 2n literals (circular layout,
 * labels "\u00ACx1","x1",\u2026), {@code edges} are the directed
 * implication edges. Build (line 2): no edges yet. One
 * line-3 Step per clause: edges added so far,
 * {@code data} = [clauseIdx], {@code highlight} =
 * [\u00ACa, b, \u00ACb, a]. One line-4 Step per SCC (Kosaraju
 * second-pass order): {@code data} = [compIdx],
 * {@code highlight} = members sorted ascending. Final
 * (line 0): {@code data} = assignment [0/1 per var], or
 * [] with {@code highlight} = [2i, 2i+1] of the first
 * conflicting variable when unsatisfiable.</p>
 *
 * <p>Demo clauses "1,2;-1,3;-2,-3;2,3" (n = 3). Edges
 * in clause order: (0,3),(2,1),(1,5),(4,0),(3,4),
 * (5,2),(2,5),(4,3). SCCs [[1,2,5],[0,3,4]];
 * assignment [0,1,0] (x1=F, x2=T, x3=F). Trace: build
 * + 4 clauses + 2 SCCs + final = 8 steps. Unsat test
 * instance: n = 2, clauses (1,2),(1,-2),(-1,2),
 * (-1,-2) \u2192 final data [].</p>
 *
 * <p>The controller validates the input (2..5
 * variables, 1..12 clauses, |a| != |b| per clause);
 * this method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class TwoSatService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CLAUSE = 3;
    private static final int LINE_SCC = 4;
    private static final int LINE_FINAL = 0;

    /**
     * Solves the 2-CNF formula in {@code word}: signed
     * 1-based literals, clauses separated by ';', the
     * two literals of a clause by ','.
     */
    public List<Step> twoSat(String word) {
        List<Step> steps = new ArrayList<>();
        List<int[]> clauses = parseClauses(word);
        if (clauses == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "2-SAT needs clauses of signed "
                            + "literals like \"1,2;-1,3\" (2..5 "
                            + "variables, 1..12 clauses).",
                    LINE_FINAL));
            return steps;
        }
        int n = 0;
        for (int[] clause : clauses) {
            n = Math.max(n, Math.max(Math.abs(clause[0]),
                    Math.abs(clause[1])));
        }
        int total = 2 * n;
        List<NodeDto> nodeDtos = snapshotNodes(n);

        // Build the implication graph clause by clause,
        // emitting one Step per clause.
        List<List<Integer>> graph = new ArrayList<>();
        List<List<Integer>> reversed = new ArrayList<>();
        for (int v = 0; v < total; v++) {
            graph.add(new ArrayList<>());
            reversed.add(new ArrayList<>());
        }
        List<EdgeDto> edgeDtos = new ArrayList<>();
        steps.add(new Step(List.of(), List.of(), List.of(),
                List.of(), "Implication graph for " + n
                        + " variables (" + total + " literals).",
                LINE_BUILD, nodeDtos, List.of()));
        for (int idx = 0; idx < clauses.size(); idx++) {
            int a = litNode(clauses.get(idx)[0]);
            int b = litNode(clauses.get(idx)[1]);
            int na = a ^ 1;
            int nb = b ^ 1;
            graph.get(na).add(b);
            reversed.get(b).add(na);
            graph.get(nb).add(a);
            reversed.get(a).add(nb);
            edgeDtos.add(new EdgeDto(na, b));
            edgeDtos.add(new EdgeDto(nb, a));
            steps.add(new Step(List.of(idx),
                    List.of(na, b, nb, a), List.of(), List.of(),
                    "Clause (" + literalName(clauses.get(idx)[0])
                            + " or " + literalName(clauses.get(idx)[1])
                            + "): add " + label(na) + " \u2192 " + label(b)
                            + " and " + label(nb) + " \u2192 " + label(a)
                            + ".",
                    LINE_CLAUSE, nodeDtos, new ArrayList<>(edgeDtos)));
        }

        // Kosaraju: first pass finishing order on the graph
        // (nodes ascending, adjacency in insertion order),
        // second pass on the reversed graph in reverse
        // finishing order.
        boolean[] visited = new boolean[total];
        List<Integer> order = new ArrayList<>();
        for (int v = 0; v < total; v++) {
            if (!visited[v]) {
                dfsFirst(graph, v, visited, order);
            }
        }
        int[] comp = new int[total];
        for (int v = 0; v < total; v++) {
            comp[v] = -1;
        }
        List<List<Integer>> comps = new ArrayList<>();
        for (int i = order.size() - 1; i >= 0; i--) {
            int v = order.get(i);
            if (comp[v] == -1) {
                List<Integer> members = new ArrayList<>();
                dfsSecond(reversed, v, comps.size(), comp, members);
                members.sort(Integer::compareTo);
                comps.add(members);
            }
        }
        for (int c = 0; c < comps.size(); c++) {
            steps.add(new Step(List.of(c), comps.get(c),
                    List.of(), List.of(),
                    "Strongly connected component " + c + ": "
                            + comps.get(c) + ".",
                    LINE_SCC, nodeDtos, new ArrayList<>(edgeDtos)));
        }

        int conflict = -1;
        List<Integer> assignment = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (comp[2 * i] == comp[2 * i + 1]) {
                conflict = i;
                break;
            }
            assignment.add(comp[2 * i + 1] > comp[2 * i] ? 1 : 0);
        }
        if (conflict >= 0) {
            steps.add(new Step(List.of(),
                    List.of(2 * conflict, 2 * conflict + 1),
                    List.of(), List.of(),
                    "Unsatisfiable: x" + (conflict + 1) + " and "
                            + "\u00ACx" + (conflict + 1) + " share a "
                            + "component.",
                    LINE_FINAL, nodeDtos, new ArrayList<>(edgeDtos)));
        } else {
            steps.add(new Step(assignment, List.of(), List.of(),
                    List.of(), "Satisfiable: " + assignmentText(
                            assignment) + ".",
                    LINE_FINAL, nodeDtos, new ArrayList<>(edgeDtos)));
        }
        return steps;
    }

    /** Kosaraju first pass: append v to order after its subtree. */
    private void dfsFirst(List<List<Integer>> graph, int v,
                          boolean[] visited, List<Integer> order) {
        visited[v] = true;
        for (int w : graph.get(v)) {
            if (!visited[w]) {
                dfsFirst(graph, w, visited, order);
            }
        }
        order.add(v);
    }

    /** Kosaraju second pass: collect one component. */
    private void dfsSecond(List<List<Integer>> reversed, int v,
                           int compId, int[] comp,
                           List<Integer> members) {
        comp[v] = compId;
        members.add(v);
        for (int w : reversed.get(v)) {
            if (comp[w] == -1) {
                dfsSecond(reversed, w, compId, comp, members);
            }
        }
    }

    /** Node id of a signed 1-based literal. */
    private int litNode(int literal) {
        int var = Math.abs(literal) - 1;
        return 2 * var + (literal > 0 ? 1 : 0);
    }

    /** Display label of a literal node ("\u00ACx1" / "x1"). */
    private String label(int node) {
        return (node % 2 == 0 ? "\u00ACx" : "x") + (node / 2 + 1);
    }

    /** Display name of a signed literal ("x1" / "\u00ACx1"). */
    private String literalName(int literal) {
        return (literal < 0 ? "\u00ACx" : "x") + Math.abs(literal);
    }

    /** "x1=F, x2=T, x3=F" for the final message. */
    private String assignmentText(List<Integer> assignment) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < assignment.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append("x").append(i + 1).append("=")
                    .append(assignment.get(i) == 1 ? "T" : "F");
        }
        return sb.toString();
    }

    /**
     * Parses "1,2;-1,3" into clause pairs, or null when
     * the input is bad (not 1..12 clauses of two nonzero
     * literals with |a| != |b|, or n outside 2..5).
     */
    private List<int[]> parseClauses(String word) {
        if (word == null || word.isBlank()) {
            return null;
        }
        String[] parts = word.trim().split(";", -1);
        if (parts.length < 1 || parts.length > 12) {
            return null;
        }
        List<int[]> clauses = new ArrayList<>();
        int n = 0;
        for (String part : parts) {
            String[] pair = part.trim().split(",", -1);
            if (pair.length != 2) {
                return null;
            }
            int a;
            int b;
            try {
                a = Integer.parseInt(pair[0].trim());
                b = Integer.parseInt(pair[1].trim());
            } catch (NumberFormatException e) {
                return null;
            }
            if (a == 0 || b == 0 || Math.abs(a) == Math.abs(b)) {
                return null;
            }
            n = Math.max(n, Math.max(Math.abs(a), Math.abs(b)));
            clauses.add(new int[]{a, b});
        }
        if (n < 2 || n > 5) {
            return null;
        }
        return clauses;
    }

    /** Circular layout over the 2n literal nodes (GraphService). */
    private List<NodeDto> snapshotNodes(int n) {
        List<NodeDto> dtos = new ArrayList<>();
        int total = 2 * n;
        for (int v = 0; v < total; v++) {
            double angle = 2 * Math.PI * v / total - Math.PI / 2;
            double x = 280 + 200 * Math.cos(angle);
            double y = 160 + 120 * Math.sin(angle);
            NodeDto dto = new NodeDto(v, v, x, y);
            dto.setLabel(label(v));
            dtos.add(dto);
        }
        return dtos;
    }
}
