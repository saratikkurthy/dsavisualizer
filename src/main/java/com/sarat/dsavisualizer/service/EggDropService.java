package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Egg Drop (Phase 33, DP v2): LeetCode 887 — the
 * fewest moves that guarantee finding the critical
 * floor in an N-floor building with K eggs. Turned
 * around: dp[m][k] is the most floors testable with m
 * moves and k eggs. One drop splits the building into
 * "egg breaks" (m-1 moves, k-1 eggs below) and "egg
 * survives" (m-1 moves, k eggs above), plus the floor
 * dropped from: dp[m][k] = dp[m-1][k-1] + dp[m-1][k] +
 * 1. Fill rows of increasing m until dp[m][K] reaches
 * N; that m is the answer.
 *
 * <p>Step shape follows the DpService convention:
 * {@code table} is the full DP snapshot (rows 0..m,
 * columns 0..K) on every step, {@code data} carries
 * the per-step facts, nodes/edges stay null. Build
 * (line 2): table = [[0,0,0]] (the m=0 row),
 * {@code data} = [0, 0]. One line-3 Step per row m:
 * {@code data} = [m, dp[m][K]]. Final (line 0):
 * {@code data} = [moves].</p>
 *
 * <p>Demo K = 2 eggs, N = 6 floors → 3 moves. Rows:
 * m=1 [0,1,1], m=2 [0,2,3], m=3 [0,3,6]. Trace:
 * 1 build + 3 rows + final = 5 steps.</p>
 *
 * <p>The controller validates the input (value = eggs
 * K, 1..5; target = floors N, 1..30); this method
 * guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class EggDropService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_ROW = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Fewest moves for {@code value} eggs and
     * {@code target} floors.
     */
    public List<Step> eggDrop(Integer value, Integer target) {
        List<Step> steps = new ArrayList<>();
        if (value == null || target == null || value < 1
                || target < 1) {
            steps.add(dpStep(List.of(), List.of(),
                    "Egg drop needs eggs (value, 1..5) and "
                            + "floors (target, 1..30).",
                    LINE_FINAL));
            return steps;
        }
        int eggs = value;
        int floors = target;
        // dp[m][k] = max floors testable with m moves, k eggs.
        List<List<Integer>> table = new ArrayList<>();
        List<Integer> zeroRow = new ArrayList<>();
        for (int k = 0; k <= eggs; k++) {
            zeroRow.add(0);
        }
        table.add(zeroRow);
        steps.add(dpStep(table, List.of(0, 0),
                "With 0 moves and any number of eggs, 0 floors "
                        + "can be tested.",
                LINE_BUILD));
        int m = 0;
        while (table.get(m).get(eggs) < floors) {
            m++;
            List<Integer> row = new ArrayList<>();
            row.add(0);
            for (int k = 1; k <= eggs; k++) {
                row.add(table.get(m - 1).get(k - 1)
                        + table.get(m - 1).get(k) + 1);
            }
            table.add(row);
            steps.add(dpStep(table, List.of(m, row.get(eggs)),
                    "With " + m + " move" + (m == 1 ? "" : "s")
                            + " and " + eggs + " egg"
                            + (eggs == 1 ? "" : "s") + ", "
                            + row.get(eggs)
                            + " floors can be tested.",
                    LINE_ROW));
        }
        steps.add(dpStep(table, List.of(m),
                eggs + " egg" + (eggs == 1 ? "" : "s") + " and "
                        + floors + " floors need " + m + " moves.",
                LINE_FINAL));
        return steps;
    }

    /** One egg-drop Step: a deep copy of the table plus data. */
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
