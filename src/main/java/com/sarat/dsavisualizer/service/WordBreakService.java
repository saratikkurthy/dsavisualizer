package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Word Break (Phase 33, DP v2): LeetCode 139 — can the
 * string be segmented into dictionary words? dp[i] is
 * true when the prefix of length i can be segmented.
 * dp[0] = true (the empty prefix); for each i from 1
 * to n, scan split points j from 0 upward — the first
 * j with dp[j] true and s[j..i) in the dictionary sets
 * dp[i] = true (break on first hit).
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is a single row [dp as 0/1 so far,
 * length i+1] on every step, {@code data} carries the
 * per-step facts, nodes/edges stay null. Build (line
 * 2): table = [[1]], {@code data} = [0, 1, -1]. One
 * line-3 Step per position i: {@code data} = [i,
 * dp[i] ? 1 : 0, hitFrom] with hitFrom = -1 when no
 * split works. Final (line 0): table = the full row,
 * {@code data} = [dp[n] ? 1 : 0].</p>
 *
 * <p>Demo s = "catsanddog", dictionary [cat, cats, and,
 * sand, dog] → true (cat+sand+dog / cats+and+dog).
 * dp = [T,F,F,T,T,F,F,T,F,F,T]; first-hit splits:
 * i=3←0, i=4←0, i=7←3, i=10←7. Trace: 1 build +
 * 10 positions + final = 12 steps.</p>
 *
 * <p>The controller validates the input (word = 1..15
 * lowercase letters, words = 1..10 dictionary words of
 * 1..15 lowercase letters); this method guards against
 * bad input anyway with a single "empty" Step.</p>
 */
@Service
public class WordBreakService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_POSITION = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Can {@code word} be segmented into the dictionary
     * {@code words}?
     */
    public List<Step> wordBreak(String word, List<String> words) {
        List<Step> steps = new ArrayList<>();
        if (word == null || word.isEmpty() || words == null
                || words.isEmpty()
                || words.stream().anyMatch(w -> w == null)) {
            steps.add(dpStep(List.of(), List.of(),
                    "Word break needs a string (word) and a "
                            + "dictionary (words).",
                    LINE_FINAL));
            return steps;
        }
        String s = word;
        Set<String> dict = new HashSet<>(words);
        int n = s.length();
        // dp[i] as 0/1, grown one position per step.
        List<Integer> dp = new ArrayList<>();
        dp.add(1);
        steps.add(dpStep(List.of(new ArrayList<>(dp)),
                List.of(0, 1, -1),
                "dp[0] = true: the empty prefix is segmentable.",
                LINE_BUILD));
        for (int i = 1; i <= n; i++) {
            int hitFrom = -1;
            for (int j = 0; j < i; j++) {
                if (dp.get(j) == 1
                        && dict.contains(s.substring(j, i))) {
                    hitFrom = j;
                    break;
                }
            }
            int value = hitFrom >= 0 ? 1 : 0;
            dp.add(value);
            String message = hitFrom >= 0
                    ? "dp[" + i + "] = true: dp[" + hitFrom
                            + "] and \"" + s.substring(hitFrom, i)
                            + "\" is a word."
                    : "dp[" + i + "] = false: no split of \""
                            + s.substring(0, i) + "\" works.";
            steps.add(dpStep(List.of(new ArrayList<>(dp)),
                    List.of(i, value, hitFrom), message,
                    LINE_POSITION));
        }
        boolean ok = dp.get(n) == 1;
        steps.add(dpStep(List.of(new ArrayList<>(dp)),
                List.of(ok ? 1 : 0),
                ok ? "\"" + s + "\" can be segmented into "
                        + "dictionary words."
                        : "\"" + s + "\" cannot be segmented.",
                LINE_FINAL));
        return steps;
    }

    /** One word-break Step: a deep copy of the table plus data. */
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
