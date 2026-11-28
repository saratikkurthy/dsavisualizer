package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Search a 2D Matrix II (Phase 33, Matrices v5):
 * LeetCode 240 — find a target in a matrix whose rows
 * and columns are both sorted ascending. Start at the
 * top-right corner: everything left of it in its row is
 * smaller, everything below it in its column is
 * larger. If the cell is greater than the target, the
 * whole column below is too big — move left. If it is
 * smaller, the whole row to the left is too small —
 * move down. Each check eliminates a row or a column,
 * so the search takes at most rows + cols checks.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Step shape: build
 * (line 2, {@code data} = [0, cols-1], the start cell)
 * + one step per checked cell (line 3, {@code data} =
 * [r, c, value], {@code highlight} = [cell]) + final
 * (line 0, {@code data} = [r, c] when found,
 * [-1, -1] when absent).</p>
 *
 * <p>Demo [[1,4,7,11],[2,5,8,12],[3,6,9,16],
 * [10,13,14,17]], target 9. Staircase path: (0,3)=11
 * (too big, move left), (0,2)=7 (too small, move
 * down), (1,2)=8 (too small, move down), (2,2)=9
 * found. Trace: 1 build + 4 checks + final = 6 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and columns with every row and column
 * sorted ascending, plus a target); this method guards
 * against bad input anyway with a single "empty"
 * Step.</p>
 */
@Service
public class Search2d2Service {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Staircase-searches the matrix in {@code word} for
     * {@code target}.
     */
    public List<Step> search2d2(String word, Integer target) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || target == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Search a 2D matrix II needs a "
                            + "sorted matrix as \"a,b,c;d,e,f\" "
                            + "(2..6 rows and columns) and a target.",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        steps.add(new Step(List.of(0, cols - 1), List.of(),
                List.of(), List.of(),
                "Search for " + target + " from the top-right "
                        + "corner (0," + (cols - 1) + ").",
                LINE_BUILD, snapshot(matrix), null));
        int r = 0;
        int c = cols - 1;
        int foundR = -1;
        int foundC = -1;
        while (r < rows && c >= 0) {
            int value = matrix[r][c];
            String message;
            if (value == target) {
                message = "Cell (" + r + "," + c + ") = " + value
                        + ": found the target.";
                foundR = r;
                foundC = c;
            } else if (value > target) {
                message = "Cell (" + r + "," + c + ") = " + value
                        + " > " + target + ": move left.";
            } else {
                message = "Cell (" + r + "," + c + ") = " + value
                        + " < " + target + ": move down.";
            }
            steps.add(new Step(List.of(r, c, value),
                    List.of(r * cols + c), List.of(), List.of(),
                    message, LINE_STEP, snapshot(matrix), null));
            if (value == target) {
                break;
            } else if (value > target) {
                c--;
            } else {
                r++;
            }
        }
        String finalMessage = foundR >= 0
                ? "Found " + target + " at (" + foundR + ","
                        + foundC + ")."
                : target + " is not in the matrix.";
        steps.add(new Step(List.of(foundR, foundC), List.of(),
                List.of(), List.of(), finalMessage, LINE_FINAL,
                snapshot(matrix), null));
        return steps;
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
