package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Regular expression matching (Phase 34, DP v3):
 * LeetCode 10 — does the pattern p match the whole
 * string s, where '.' matches any single character
 * and '*' matches zero or more of the preceding
 * character? dp[i][j] is true when s[0..i) matches
 * p[0..j). dp[0][0] = true; dp[0][j] via '*' =
 * dp[0][j-2]. For a cell: if p[j-1] is '*', dp[i][j] =
 * dp[i][j-2] (zero copies) or dp[i-1][j] with the
 * starred character matching s[i-1] (one more copy);
 * otherwise dp[i][j] = dp[i-1][j-1] with p[j-1]
 * matching s[i-1] ('.' or equal).
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is the full (n+1)x(m+1) snapshot of
 * 0/1 on every step, {@code data} carries the
 * per-step facts, nodes/edges stay null. Build (line
 * 2): row 0 initialized, {@code data} = []. One line-3
 * Step per cell in row-major order: {@code data} =
 * [i, j, val]. Final (line 0): {@code data} =
 * [answer].</p>
 *
 * <p>Demo s = "aab", p = "c*a*b" → true. Table:
 * [[1,0,1,0,1,0],[0,0,0,1,1,0],[0,0,0,0,1,0],
 * [0,0,0,0,0,1]]. Trace: build + 15 cells + final =
 * 17 steps.</p>
 *
 * <p>The controller validates the input (s = 1..8
 * lowercase letters, p = 1..8 of lowercase / '.' /
 * '*', no leading '*', no '**'); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class RegexMatchService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CELL = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Matches {@code word} (s) against the pattern in
     * {@code words.get(0)} (p).
     */
    public List<Step> regexMatch(String word, List<String> words) {
        List<Step> steps = new ArrayList<>();
        String s = word;
        String p = (words == null || words.isEmpty())
                ? null : words.get(0);
        if (s == null || s.isEmpty() || !isValidPattern(p)) {
            steps.add(dpStep(List.of(), List.of(),
                    "Regex matching needs a string (word) and "
                            + "a pattern (words) of lowercase "
                            + "letters, '.' and '*'.",
                    LINE_FINAL));
            return steps;
        }
        int n = s.length();
        int m = p.length();
        List<List<Integer>> table = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j <= m; j++) {
                row.add(0);
            }
            table.add(row);
        }
        table.get(0).set(0, 1);
        for (int j = 2; j <= m; j++) {
            if (p.charAt(j - 1) == '*') {
                table.get(0).set(j, table.get(0).get(j - 2));
            }
        }
        steps.add(dpStep(table, List.of(),
                "dp[0][0] = true; a leading \"x*\" can match "
                        + "the empty string.",
                LINE_BUILD));
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int val;
                if (p.charAt(j - 1) == '*') {
                    boolean zero = table.get(i).get(j - 2) == 1;
                    boolean oneMore = table.get(i - 1).get(j) == 1
                            && (p.charAt(j - 2) == '.'
                            || p.charAt(j - 2) == s.charAt(i - 1));
                    val = (zero || oneMore) ? 1 : 0;
                } else {
                    val = (table.get(i - 1).get(j - 1) == 1
                            && (p.charAt(j - 1) == '.'
                            || p.charAt(j - 1) == s.charAt(i - 1)))
                            ? 1 : 0;
                }
                table.get(i).set(j, val);
                steps.add(dpStep(table, List.of(i, j, val),
                        "dp[" + i + "][" + j + "] = "
                                + (val == 1 ? "true" : "false") + ".",
                        LINE_CELL));
            }
        }
        int answer = table.get(n).get(m);
        steps.add(dpStep(table, List.of(answer),
                answer == 1 ? "\"" + p + "\" matches \"" + s + "\"."
                        : "\"" + p + "\" does not match \"" + s
                                + "\".",
                LINE_FINAL));
        return steps;
    }

    /** Lowercase / '.' / '*' only, no leading '*', no '**'. */
    private boolean isValidPattern(String p) {
        if (p == null || p.isEmpty() || p.charAt(0) == '*') {
            return false;
        }
        for (int i = 0; i < p.length(); i++) {
            char ch = p.charAt(i);
            if (!((ch >= 'a' && ch <= 'z') || ch == '.' || ch == '*')) {
                return false;
            }
            if (ch == '*' && i + 1 < p.length()
                    && p.charAt(i + 1) == '*') {
                return false;
            }
        }
        return true;
    }

    /** One regex-match Step: a deep copy of the table plus data. */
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
