package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Median in a Row-Wise Sorted Matrix (Phase 33,
 * Matrices v5): binary search on the VALUE. The median
 * lies between the smallest first element and the
 * largest last element. For a candidate mid, count the
 * elements &lt;= mid by summing each row's upper bound
 * (a per-row binary search). The median is the
 * smallest value whose count reaches rows*cols/2 + 1:
 * below that, lo = mid + 1; otherwise hi = mid.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Step shape: build
 * (line 2, {@code data} = [lo, hi]) + one step per
 * binary-search iteration (line 3, {@code data} =
 * [lo, hi, mid, count] with lo/hi before the update) +
 * final (line 0, {@code data} = [median]).</p>
 *
 * <p>Demo [[1,3,5],[2,6,9],[3,6,9]] → median 5
 * (sorted: 1,2,3,3,5,6,6,9,9). Iterations
 * (lo,hi,mid,count): (1,9,5,5), (1,5,3,4), (4,5,4,4).
 * Trace: 1 build + 3 iterations + final = 5 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and columns with every row sorted
 * ascending and an odd element count); this method
 * guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class RowMedianService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /** Finds the median of the row-wise sorted matrix in {@code word}. */
    public List<Step> rowMedian(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Row-wise median needs a matrix "
                            + "as \"a,b,c;d,e,f\" (2..6 rows and "
                            + "columns, each row sorted).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        int need = rows * cols / 2 + 1;
        int lo = matrix[0][0];
        int hi = matrix[0][cols - 1];
        for (int r = 1; r < rows; r++) {
            lo = Math.min(lo, matrix[r][0]);
            hi = Math.max(hi, matrix[r][cols - 1]);
        }
        steps.add(new Step(List.of(lo, hi), List.of(), List.of(),
                List.of(),
                "Find the median: binary search the value "
                        + "between " + lo + " and " + hi
                        + " (need " + need + " elements <= it).",
                LINE_BUILD, snapshot(matrix), null));
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            int count = countLe(matrix, mid);
            String message = "mid = " + mid + ": " + count
                    + " elements are <= " + mid + ". "
                    + (count < need
                            ? "Below " + need + ", so lo = "
                                    + (mid + 1) + "."
                            : "At least " + need + ", so hi = "
                                    + mid + ".");
            steps.add(new Step(List.of(lo, hi, mid, count),
                    List.of(), List.of(), List.of(), message,
                    LINE_STEP, snapshot(matrix), null));
            if (count < need) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        steps.add(new Step(List.of(lo), List.of(), List.of(),
                List.of(), "The median is " + lo + ".",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /** Counts elements &lt;= x as the sum of per-row upper bounds. */
    private int countLe(int[][] matrix, int x) {
        int count = 0;
        for (int[] row : matrix) {
            count += upperBound(row, x);
        }
        return count;
    }

    /** First index in the sorted row whose value is &gt; x. */
    private int upperBound(int[] row, int x) {
        int lo = 0;
        int hi = row.length;
        while (lo < hi) {
            int mid = (lo + hi) / 2;
            if (row[mid] <= x) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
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
