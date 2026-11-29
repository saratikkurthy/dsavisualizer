package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Decode Ways (Phase 33, DP v2): LeetCode 91 — count
 * the ways to decode a digit string where '1'..'26'
 * map to 'A'..'Z'. dp[i] is the number of decodings of
 * the first i digits. dp[0] = 1 (the empty string);
 * each new digit can stand alone (if it is not '0',
 * adding dp[i-1] ways) or pair with the previous digit
 * (if the two-digit number is 10..26, adding dp[i-2]
 * ways): dp[i] = one + two.
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is a single row [dp so far] on every
 * step, {@code data} carries the per-step facts,
 * nodes/edges stay null. Build (line 2): table =
 * [[1]], {@code data} = [0, 0, 0, 1]. One line-3 Step
 * per position i: {@code data} = [i, one, two, dp[i]].
 * Final (line 0): table = the full row, {@code data} =
 * [dp[n]].</p>
 *
 * <p>Demo s = "1226" → 5 ways. dp = [1,1,2,3,5]; per
 * position (one-digit ways, two-digit ways): i=1
 * (1,0), i=2 (1,1), i=3 (2,1), i=4 (3,2). Trace:
 * 1 build + 4 positions + final = 6 steps.</p>
 *
 * <p>The controller validates the input (word = 1..15
 * digits); this method guards against bad input anyway
 * with a single "empty" Step.</p>
 */
@Service
public class DecodeWaysService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_POSITION = 3;
    private static final int LINE_FINAL = 0;

    /** Counts the decodings of the digit string in {@code word}. */
    public List<Step> decodeWays(String word) {
        List<Step> steps = new ArrayList<>();
        if (word == null || word.isEmpty()
                || !word.chars().allMatch(Character::isDigit)) {
            steps.add(dpStep(List.of(), List.of(),
                    "Decode ways needs a digit string (word).",
                    LINE_FINAL));
            return steps;
        }
        String s = word;
        int n = s.length();
        // dp[i] = decodings of the first i digits, grown per step.
        List<Integer> dp = new ArrayList<>();
        dp.add(1);
        steps.add(dpStep(List.of(new ArrayList<>(dp)),
                List.of(0, 0, 0, 1),
                "dp[0] = 1: the empty string has one decoding.",
                LINE_BUILD));
        for (int i = 1; i <= n; i++) {
            int one = s.charAt(i - 1) != '0' ? dp.get(i - 1) : 0;
            int two = 0;
            if (i >= 2) {
                int pair = Integer.parseInt(s.substring(i - 2, i));
                if (pair >= 10 && pair <= 26) {
                    two = dp.get(i - 2);
                }
            }
            int value = one + two;
            dp.add(value);
            steps.add(dpStep(List.of(new ArrayList<>(dp)),
                    List.of(i, one, two, value),
                    "dp[" + i + "] = " + one + " (digit '"
                            + s.charAt(i - 1) + "' alone) + " + two
                            + " (pair) = " + value + ".",
                    LINE_POSITION));
        }
        steps.add(dpStep(List.of(new ArrayList<>(dp)),
                List.of(dp.get(n)),
                "\"" + s + "\" has " + dp.get(n) + " decoding"
                        + (dp.get(n) == 1 ? "" : "s") + ".",
                LINE_FINAL));
        return steps;
    }

    /** One decode-ways Step: a deep copy of the table plus data. */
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
