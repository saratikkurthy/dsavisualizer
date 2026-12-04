package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Palindrome partitioning (Phase 34, DP v3): LeetCode
 * 131 — split the string so every piece is a
 * palindrome, and enumerate the partitions. First the
 * n x n palindrome matrix pal[i][j] is computed by
 * increasing length (pal[i][i] = true, pal[i][i+1] =
 * s[i] == s[i+1], pal[i][j] = s[i] == s[j] and
 * pal[i+1][j-1]). Then a depth-first search tries cuts
 * in order (start ascending, end ascending), recursing
 * whenever s[start..end] is a palindrome and recording
 * a partition whenever the whole string is consumed.
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is the palindrome matrix (0/1),
 * computed at build and carried on every step,
 * {@code data} carries the per-step facts, nodes/edges
 * stay null. Build (line 2): {@code data} = []. One
 * line-3 Step per tried cut in DFS order: {@code data}
 * = [start, end, isPal ? 1 : 0, partitionsFoundSoFar],
 * {@code highlight} = [start, end]. Final (line 0):
 * {@code data} = [partitionCount].</p>
 *
 * <p>Demo s = "aab". pal = [[1,1,0],[0,1,0],[0,0,1]].
 * Cuts: (0,0,1,0),(1,1,1,0),(2,2,1,0),(1,2,0,1),
 * (0,1,1,1),(2,2,1,1),(0,2,0,2). Partitions: [a,a,b],
 * [aa,b] → 2. Trace: build + 7 cuts + final = 9
 * steps.</p>
 *
 * <p>The controller validates the input (word = 1..6
 * lowercase letters); this method guards against bad
 * input anyway with a single "empty" Step.</p>
 */
@Service
public class PalPartitionService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CUT = 3;
    private static final int LINE_FINAL = 0;

    /** Enumerates the palindrome partitions of {@code word}. */
    public List<Step> palPartition(String word) {
        List<Step> steps = new ArrayList<>();
        if (word == null || word.isEmpty()) {
            steps.add(dpStep(List.of(), List.of(), List.of(),
                    "Palindrome partitioning needs a string "
                            + "(word) of lowercase letters.",
                    LINE_FINAL));
            return steps;
        }
        String s = word;
        int n = s.length();
        // Palindrome matrix by increasing substring length.
        List<List<Integer>> pal = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j < n; j++) {
                row.add(0);
            }
            pal.add(row);
        }
        for (int i = 0; i < n; i++) {
            pal.get(i).set(i, 1);
        }
        for (int i = 0; i + 1 < n; i++) {
            pal.get(i).set(i + 1,
                    s.charAt(i) == s.charAt(i + 1) ? 1 : 0);
        }
        for (int len = 3; len <= n; len++) {
            for (int i = 0; i + len <= n; i++) {
                int j = i + len - 1;
                pal.get(i).set(j, (s.charAt(i) == s.charAt(j)
                        && pal.get(i + 1).get(j - 1) == 1) ? 1 : 0);
            }
        }
        steps.add(dpStep(pal, List.of(), List.of(),
                "Palindrome table for \"" + s + "\": pal[i][j] "
                        + "= 1 when s[i..j] reads the same "
                        + "backwards.",
                LINE_BUILD));
        List<List<String>> partitions = new ArrayList<>();
        dfs(s, pal, 0, new ArrayList<>(), partitions, steps);
        steps.add(dpStep(pal, List.of(partitions.size()),
                List.of(),
                partitions.size() + " palindrome partitions: "
                        + partitions + ".",
                LINE_FINAL));
        return steps;
    }

    /**
     * DFS over cuts: emits one Step per tried cut, then
     * recurses when the piece is a palindrome; records
     * a partition when the whole string is consumed.
     */
    private void dfs(String s, List<List<Integer>> pal, int start,
                     List<String> path,
                     List<List<String>> partitions,
                     List<Step> steps) {
        int n = s.length();
        if (start == n) {
            partitions.add(new ArrayList<>(path));
            return;
        }
        for (int end = start; end < n; end++) {
            int isPal = pal.get(start).get(end);
            steps.add(dpStep(pal,
                    List.of(start, end, isPal, partitions.size()),
                    List.of(start, end),
                    "Cut \"" + s.substring(start, end + 1) + "\": "
                            + (isPal == 1 ? "palindrome, recurse."
                            : "not a palindrome, skip."),
                    LINE_CUT));
            if (isPal == 1) {
                path.add(s.substring(start, end + 1));
                dfs(s, pal, end + 1, path, partitions, steps);
                path.remove(path.size() - 1);
            }
        }
    }

    /** One pal-partition Step: the pal table, data, highlight. */
    private Step dpStep(List<List<Integer>> table,
                        List<Integer> data,
                        List<Integer> highlight, String message,
                        int line) {
        Step step = new Step(new ArrayList<>(data),
                new ArrayList<>(highlight), List.of(), List.of(),
                message, line);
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
