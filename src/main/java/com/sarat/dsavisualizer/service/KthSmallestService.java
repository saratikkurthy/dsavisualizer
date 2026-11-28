package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Kth Smallest in a Sorted Matrix (Phase 33, Matrices
 * v5): LeetCode 378 — binary search on the VALUE. The
 * answer lies between the top-left and bottom-right
 * corners. For a candidate mid, count how many elements
 * are &lt;= mid with a staircase walk from the
 * bottom-left corner (when grid[r][c] &lt;= mid, the
 * whole column above it counts too). If the count is
 * below k the answer is larger (lo = mid + 1),
 * otherwise hi = mid. When lo == hi, that value is the
 * kth smallest.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Step shape: build
 * (line 2, {@code data} = [lo, hi]) + one step per
 * binary-search iteration (line 3, {@code data} =
 * [lo, hi, mid, count] with lo/hi before the update) +
 * final (line 0, {@code data} = [answer]).</p>
 *
 * <p>Demo [[1,5,9],[10,11,13],[12,13,15]], k = 8 → 13
 * (flattened sorted: 1,5,9,10,11,12,13,13,15).
 * Iterations (lo,hi,mid,count): (1,15,8,2),
 * (9,15,12,6), (13,15,14,8), (13,14,13,8). Trace:
 * 1 build + 4 iterations + final = 6 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and columns with every row and column
 * sorted ascending, plus k with 1 &lt;= k &lt;= rows*cols);
 * this method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class KthSmallestService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Finds the kth smallest ({@code target} = k) in the
     * sorted matrix in {@code word}.
     */
    public List<Step> kthSmallest(String word, Integer target) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || target == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Kth smallest needs a sorted "
                            + "matrix as \"a,b,c;d,e,f\" (2..6 rows "
                            + "and columns) and a k (target).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        int k = target;
        if (k < 1 || k > rows * cols) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "k must be between 1 and "
                            + (rows * cols) + " for this matrix.",
                    LINE_FINAL));
            return steps;
        }
        int lo = matrix[0][0];
        int hi = matrix[rows - 1][cols - 1];
        steps.add(new Step(List.of(lo, hi), List.of(), List.of(),
                List.of(),
                "Find the " + ordinal(k) + " smallest: binary "
                        + "search the value between " + lo
                        + " and " + hi + ".",
                LINE_BUILD, snapshot(matrix), null));
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            int count = countLe(matrix, mid);
            String message = "mid = " + mid + ": " + count
                    + " elements are <= " + mid + ". "
                    + (count < k
                            ? "Too few, so lo = " + (mid + 1) + "."
                            : "Enough, so hi = " + mid + ".");
            steps.add(new Step(List.of(lo, hi, mid, count),
                    List.of(), List.of(), List.of(), message,
                    LINE_STEP, snapshot(matrix), null));
            if (count < k) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        steps.add(new Step(List.of(lo), List.of(), List.of(),
                List.of(),
                "The " + ordinal(k) + " smallest element is "
                        + lo + ".",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /**
     * Counts elements &lt;= x by a staircase walk from the
     * bottom-left corner.
     */
    private int countLe(int[][] matrix, int x) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int count = 0;
        int r = rows - 1;
        int c = 0;
        while (r >= 0 && c < cols) {
            if (matrix[r][c] <= x) {
                count += r + 1;
                c++;
            } else {
                r--;
            }
        }
        return count;
    }

    /** "1st", "2nd", "3rd", "8th", ... */
    private String ordinal(int k) {
        String suffix;
        int lastTwo = k % 100;
        if (lastTwo >= 11 && lastTwo <= 13) {
            suffix = "th";
        } else {
            suffix = switch (k % 10) {
                case 1 -> "st";
                case 2 -> "nd";
                case 3 -> "rd";
                default -> "th";
            };
        }
        return k + suffix;
    }

    /** One NodeDto per cell: id = r*cols+c, value = cell value. */
    private static List<NodeDto> snapshot(int[][] matrix) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        List<NodeDto> nodes = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                NodeDto dto = new NodeDto(r * cols + c, matrix[r][c], 0, 0);
                dto.setLabel(r + "," + c);
                nodes.add(dto);
            }
        }
        return nodes;
    }

    /** Parses "1,0,1;0,1,0" into an int matrix (2..6 x 2..6), or null. */
    private int[][] parseMatrix(String word) {
        if (word == null || word.isBlank()) {
            return null;
        }
        String[] rows = word.trim().split(";", -1);
        if (rows.length < 2 || rows.length > 6) {
            return null;
        }
        int[][] result = null;
        for (int i = 0; i < rows.length; i++) {
            String[] cells = rows[i].trim().split(",", -1);
            if (result == null) {
                if (cells.length < 2 || cells.length > 6) {
                    return null;
                }
                result = new int[rows.length][cells.length];
            } else if (cells.length != result[0].length) {
                return null;
            }
            try {
                for (int j = 0; j < cells.length; j++) {
                    int v = Integer.parseInt(cells[j].trim());
                    if (v < -999 || v > 999) {
                        return null;
                    }
                    result[i][j] = v;
                }
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return result;
    }
}
