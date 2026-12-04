package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Distinct subsequences (Phase 34, DP v3): LeetCode
 * 115 — count how many distinct subsequences of s
 * equal t. dp[i][j] is the number of ways to form
 * t[0..j) from s[0..i). The empty target can be formed
 * exactly one way, so dp[i][0] = 1 for every i. For a
 * cell: dp[i][j] = dp[i-1][j] (skip s[i-1]) plus
 * dp[i-1][j-1] when s[i-1] == t[j-1] (take s[i-1] as
 * the next character of t).
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is the full (n+1)x(m+1) snapshot of
 * counts on every step, {@code data} carries the
 * per-step facts, nodes/edges stay null. Build (line
 * 2): column 0 initialized, {@code data} = []. One
 * line-3 Step per cell in row-major order:
 * {@code data} = [i, j, val]. Final (line 0):
 * {@code data} = [answer].</p>
 *
 * <p>Demo s = "babgbag", t = "bag" → 5. Table:
 * [[1,0,0,0],[1,1,0,0],[1,1,1,0],[1,2,1,0],[1,2,1,1],
 * [1,3,1,1],[1,3,4,1],[1,3,4,5]]. Trace: build + 21
 * cells + final = 23 steps.</p>
 *
 * <p>The controller validates the input (s = 1..8
 * lowercase letters, t = 1..6 lowercase letters with
 * |t| &lt;= |s|); this method guards against bad input
 * anyway with a single "empty" Step.</p>
 */
@Service
public class DistinctSubseqService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CELL = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Counts the distinct subsequences of {@code word}
     * (s) equal to {@code words.get(0)} (t).
     */
    public List<Step> distinctSubseq(String word,
                                     List<String> words) {
        List<Step> steps = new ArrayList<>();
        String s = word;
        String t = (words == null || words.isEmpty())
                ? null : words.get(0);
        if (s == null || s.isEmpty() || t == null || t.isEmpty()) {
            steps.add(dpStep(List.of(), List.of(),
                    "Distinct subsequences needs a string "
                            + "(word) and a target (words).",
                    LINE_FINAL));
            return steps;
        }
        int n = s.length();
        int m = t.length();
        List<List<Integer>> table = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j <= m; j++) {
                row.add(0);
            }
            table.add(row);
        }
        for (int i = 0; i <= n; i++) {
            table.get(i).set(0, 1);
        }
        steps.add(dpStep(table, List.of(),
                "dp[i][0] = 1: the empty target is one "
                        + "subsequence of any prefix.",
                LINE_BUILD));
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int val = table.get(i - 1).get(j)
                        + (s.charAt(i - 1) == t.charAt(j - 1)
                        ? table.get(i - 1).get(j - 1) : 0);
                table.get(i).set(j, val);
                steps.add(dpStep(table, List.of(i, j, val),
                        "dp[" + i + "][" + j + "] = " + val + ".",
                        LINE_CELL));
            }
        }
        int answer = table.get(n).get(m);
        steps.add(dpStep(table, List.of(answer),
                "\"" + t + "\" appears as a subsequence of \""
                        + s + "\" " + answer + " times.",
                LINE_FINAL));
        return steps;
    }

    /** One distinct-subseq Step: a deep copy of the table plus data. */
    private Step dpStep(List<List<Integer>> table,
                        List<Integer> data, String message,
                        int line) {
        Step step = new Step(new ArrayList<>(data), List.of(),
                List.of(), List.of(), message, line);
        step.setTable(copyTable(table));
        return step;
    }

    /** Deep copy of the DP table, so later steps never mutate it. */
    private List<List<Integer>> copyTable(List<List<Integer>> table) {
        List<List<Integer>> copy = new ArrayList<>();
        for (List<Integer> row : table) {
            copy.add(new ArrayList<>(row));
        }
        return copy;
    }
}
