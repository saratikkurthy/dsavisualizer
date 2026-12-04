package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Reshape matrix (Phase 34, Matrices v6): LeetCode
 * 566 — read the matrix in row-major order and write
 * the same elements into a new rows x cols grid, also
 * row-major. The reshape is only possible when the
 * element count matches: newRows * newCols must equal
 * the number of elements. The element at flat index k
 * lands at (k / newCols, k % newCols).
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = the NEW grid's cells (id =
 * r*newCols+c, {@code value} = the moved element, 0 =
 * still empty, {@code label} = "r,c"), no
 * {@code edges} (null); LINE_BUILD = 2, LINE_STEP = 3,
 * LINE_FINAL = 0. Build (line 2): {@code data} =
 * [oldRows, oldCols]. One line-3 Step per element:
 * {@code data} = [flatIdx, newR, newC, value],
 * {@code highlight} = [new cell]. Final (line 0):
 * {@code data} = [newRows, newCols].</p>
 *
 * <p>Demo "1,2;3,4;5,6" (3x2) → 2x3. Output:
 * [[1,2,3],[4,5,6]]. Trace: build + 6 elements +
 * final = 8 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and columns, new rows/cols 1..6, matching
 * element count); this method guards against bad
 * input anyway with a single "empty" Step.</p>
 */
@Service
public class ReshapeService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Reshapes the matrix in {@code word} to
     * {@code value} rows x {@code target} columns.
     */
    public List<Step> reshape(String word, Integer value,
                              Integer target) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || value == null || target == null
                || value < 1 || value > 6
                || target < 1 || target > 6
                || value * target != matrix.length
                        * matrix[0].length) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Reshape needs a matrix as "
                            + "\"a,b,c;d,e,f\" (2..6 rows and "
                            + "columns) plus new rows (value) and "
                            + "columns (target), 1..6, with a "
                            + "matching element count.",
                    LINE_FINAL));
            return steps;
        }
        int oldRows = matrix.length;
        int oldCols = matrix[0].length;
        int newRows = value;
        int newCols = target;
        int[][] out = new int[newRows][newCols];
        steps.add(new Step(List.of(oldRows, oldCols), List.of(),
                List.of(), List.of(),
                "Reshape the " + oldRows + "x" + oldCols
                        + " matrix into " + newRows + "x" + newCols
                        + ", row-major.",
                LINE_BUILD, snapshot(out), null));
        int flatIdx = 0;
        for (int r = 0; r < oldRows; r++) {
            for (int c = 0; c < oldCols; c++) {
                int newR = flatIdx / newCols;
                int newC = flatIdx % newCols;
                int element = matrix[r][c];
                out[newR][newC] = element;
                steps.add(new Step(
                        List.of(flatIdx, newR, newC, element),
                        List.of(newR * newCols + newC),
                        List.of(), List.of(),
                        "Element " + flatIdx + " (" + element
                                + ") goes to (" + newR + ","
                                + newC + ").",
                        LINE_STEP, snapshot(out), null));
                flatIdx++;
            }
        }
        steps.add(new Step(List.of(newRows, newCols), List.of(),
                List.of(), List.of(),
                "Reshaped to " + newRows + "x" + newCols + ".",
                LINE_FINAL, snapshot(out), null));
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

    /** Parses "1,2,3;4,5,6" into an int matrix (2..6 x 2..6), or null. */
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
