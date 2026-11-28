package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Burst Balloons (Phase 33, DP v2): LeetCode 312 —
 * burst every balloon to maximise the coins; bursting
 * balloon k pays a[left] * a[k] * a[right] where left
 * and right are its still-unburst neighbours. Pad the
 * array with 1s at both ends, then fill dp[i][j] = the
 * best coins from bursting everything strictly between
 * i and j: try every k in (i, j) as the LAST balloon
 * burst in that interval, dp[i][j] = max over k of
 * a[i]*a[k]*a[j] + dp[i][k] + dp[k][j]. Intervals are
 * filled by increasing length; ties keep the FIRST k
 * (strict &gt; comparison).
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is the full DP snapshot (n x n over
 * the padded array) on every step, {@code data}
 * carries the per-step facts, nodes/edges stay null.
 * Build (line 2): table = all zeros, {@code data} =
 * []. One line-3 Step per interval cell:
 * {@code data} = [i, j, k, value]. Final (line 0):
 * {@code data} = [dp[0][n-1]].</p>
 *
 * <p>Demo [3,1,5,8] → 167. Padded [1,3,1,5,8,1]; the
 * 10 interval cells (i,j,k,value): (0,2,1,3),
 * (1,3,2,15), (2,4,3,40), (3,5,4,40), (0,3,1,30),
 * (1,4,3,135), (2,5,4,48), (0,4,1,159), (1,5,4,159),
 * (0,5,4,167). Trace: 1 build + 10 cells + final =
 * 12 steps.</p>
 *
 * <p>The controller validates the input (2..6 balloon
 * values, each 1..99); this method guards against bad
 * input anyway with a single "empty" Step.</p>
 */
@Service
public class BurstBalloonsService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_CELL = 3;
    private static final int LINE_FINAL = 0;

    /** Maximum coins from bursting the balloons in {@code values}. */
    public List<Step> burstBalloons(List<Integer> values) {
        List<Step> steps = new ArrayList<>();
        if (values == null || values.isEmpty()
                || values.stream().anyMatch(v -> v == null)) {
            steps.add(dpStep(List.of(), List.of(),
                    "Burst balloons needs 2..6 balloon values.",
                    LINE_FINAL));
            return steps;
        }
        // Pad with 1s: a = [1, values..., 1].
        List<Integer> a = new ArrayList<>();
        a.add(1);
        a.addAll(values);
        a.add(1);
        int n = a.size();
        List<List<Integer>> table = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j < n; j++) {
                row.add(0);
            }
            table.add(row);
        }
        steps.add(dpStep(table, List.of(),
                "Pad the balloons with 1s: " + a + ". Fill "
                        + "intervals by increasing length.",
                LINE_BUILD));
        for (int len = 2; len < n; len++) {
            for (int i = 0; i + len < n; i++) {
                int j = i + len;
                int best = -1;
                int bestK = -1;
                for (int k = i + 1; k < j; k++) {
                    int candidate = a.get(i) * a.get(k) * a.get(j)
                            + table.get(i).get(k)
                            + table.get(k).get(j);
                    // Strict ">" so the first k wins ties.
                    if (candidate > best) {
                        best = candidate;
                        bestK = k;
                    }
                }
                table.get(i).set(j, best);
                steps.add(dpStep(table, List.of(i, j, bestK, best),
                        "dp[" + i + "][" + j + "] = " + best
                                + " (burst " + bestK + " last: "
                                + a.get(i) + "*" + a.get(bestK)
                                + "*" + a.get(j) + " + dp[" + i
                                + "][" + bestK + "] + dp[" + bestK
                                + "][" + j + "]).",
                        LINE_CELL));
            }
        }
        int answer = table.get(0).get(n - 1);
        steps.add(dpStep(table, List.of(answer),
                "Maximum coins: " + answer + ".", LINE_FINAL));
        return steps;
    }

    /** One burst-balloons Step: a deep copy of the table plus data. */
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
