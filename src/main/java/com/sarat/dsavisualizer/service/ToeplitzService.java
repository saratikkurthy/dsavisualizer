package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Toeplitz check (Phase 34, Matrices v6): LeetCode
 * 766 — a matrix is Toeplitz when every diagonal from
 * top-left to bottom-right is constant, i.e. each cell
 * equals its top-left neighbour: matrix[r][c] ==
 * matrix[r-1][c-1] for all r &gt;= 1, c &gt;= 1. The
 * trace compares every such cell in row-major order
 * (all of them, even after a mismatch, so the learner
 * sees the whole check).
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Build (line 2):
 * {@code data} = [0] (cells compared so far). One
 * line-3 Step per compared cell: {@code data} =
 * [r, c, ok ? 1 : 0], {@code highlight} = [id(r,c),
 * id(r-1,c-1)]. Final (line 0): {@code data} = [1]
 * when Toeplitz, [0] otherwise.</p>
 *
 * <p>Demo "1,2,3;4,1,2;5,4,1" → true. Checks:
 * (1,1,1),(1,2,1),(2,1,1),(2,2,1). Trace: build + 4
 * checks + final = 6 steps. False instance for tests:
 * [[1,2],[2,2]] → false.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and columns); this method guards against
 * bad input anyway with a single "empty" Step.</p>
 */
@Service
public class ToeplitzService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /** Checks whether the matrix in {@code word} is Toeplitz. */
    public List<Step> toeplitz(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Toeplitz check needs a matrix "
                            + "as \"a,b,c;d,e,f\" (2..6 rows and "
                            + "columns).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(), "Check every cell against its "
                        + "top-left neighbour.",
                LINE_BUILD, snapshot(matrix), null));
        boolean ok = true;
        for (int r = 1; r < rows; r++) {
            for (int c = 1; c < cols; c++) {
                boolean good = matrix[r][c] == matrix[r - 1][c - 1];
                ok = ok && good;
                steps.add(new Step(
                        List.of(r, c, good ? 1 : 0),
                        List.of(r * cols + c,
                                (r - 1) * cols + (c - 1)),
                        List.of(), List.of(),
                        "Cell (" + r + "," + c + ") = " + matrix[r][c]
                                + " vs (" + (r - 1) + "," + (c - 1)
                                + ") = " + matrix[r - 1][c - 1]
                                + (good ? ": match." : ": differ."),
                        LINE_STEP, snapshot(matrix), null));
            }
        }
        steps.add(new Step(List.of(ok ? 1 : 0), List.of(),
                List.of(), List.of(),
                ok ? "The matrix is Toeplitz: every diagonal "
                        + "is constant."
                        : "Not Toeplitz: a diagonal changes value.",
                LINE_FINAL, snapshot(matrix), null));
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
