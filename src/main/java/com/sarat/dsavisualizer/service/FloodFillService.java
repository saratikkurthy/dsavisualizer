package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Flood Fill (Phase 32, Matrices v4): LeetCode 733 —
 * recolor the connected region of cells sharing the
 * start cell's color, spreading 4-directionally. BFS
 * from the start cell over cells equal to the start
 * cell's ORIGINAL color.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Neighbour order is
 * up, right, down, left (pinned). Unlike Islands,
 * {@code nodes.value} MUTATES: each Step's nodes show
 * the grid after that fill (the Set Zeroes precedent).
 * Step shape: build (line 2, the original grid,
 * {@code data} = [0]) + one step per filled cell (line
 * 3, {@code highlight} = [cell], {@code data} = [cells
 * filled so far]) + final (line 0, the filled grid,
 * {@code data} = [total filled]). When the start cell
 * already has the new color there are no fill steps:
 * build + final only.</p>
 *
 * <p>Demo grid "1,1,1,1;1,1,0,1;1,0,1,1" (3x4), start
 * (1,1), new color 2. Fill order (cell ids r*4+c): 5,
 * 1, 4, 2, 0, 8, 3, 7, 11, 10 — all ten 1s. Trace: 1
 * build + 10 fills + final = 12 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and 2..6 columns, a startCell [row, col]
 * in bounds, a value); this method guards against bad
 * input anyway with a single "empty" Step.</p>
 */
@Service
public class FloodFillService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;
    private static final int[][] DIRS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    /**
     * Flood-fills the matrix in {@code word} from
     * {@code startCell} ([row, col]) with color
     * {@code value}.
     */
    public List<Step> floodFill(String word, List<Integer> startCell,
                                Integer value) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || startCell == null
                || startCell.size() != 2 || startCell.get(0) == null
                || startCell.get(1) == null || value == null) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Flood fill needs a matrix as "
                            + "\"a,b,c;d,e,f\", a start cell "
                            + "[row, col] and a new color.",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        int sr = startCell.get(0);
        int sc = startCell.get(1);
        if (sr < 0 || sr >= rows || sc < 0 || sc >= cols) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Start cell (" + sr + "," + sc
                            + ") is outside the " + rows + "x" + cols
                            + " grid.",
                    LINE_FINAL, snapshot(matrix), null));
            return steps;
        }
        int oldColor = matrix[sr][sc];
        int newColor = value;
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Flood fill from (" + sr + "," + sc + "): recolor "
                        + oldColor + " to " + newColor + ".",
                LINE_BUILD, snapshot(matrix), null));
        int filled = 0;
        if (oldColor != newColor) {
            Deque<int[]> queue = new ArrayDeque<>();
            matrix[sr][sc] = newColor;
            filled++;
            steps.add(new Step(List.of(filled),
                    List.of(sr * cols + sc), List.of(), List.of(),
                    "Fill (" + sr + "," + sc + ") with " + newColor
                            + ".",
                    LINE_STEP, snapshot(matrix), null));
            queue.add(new int[]{sr, sc});
            while (!queue.isEmpty()) {
                int[] cell = queue.poll();
                for (int[] d : DIRS) {
                    int nr = cell[0] + d[0];
                    int nc = cell[1] + d[1];
                    if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                            && matrix[nr][nc] == oldColor) {
                        matrix[nr][nc] = newColor;
                        filled++;
                        steps.add(new Step(List.of(filled),
                                List.of(nr * cols + nc), List.of(),
                                List.of(),
                                "Fill (" + nr + "," + nc + ") with "
                                        + newColor + ".",
                                LINE_STEP, snapshot(matrix), null));
                        queue.add(new int[]{nr, nc});
                    }
                }
            }
        }
        steps.add(new Step(List.of(filled), List.of(), List.of(),
                List.of(),
                filled == 0
                        ? "Start cell already has color " + newColor
                                + " \u2014 nothing to fill."
                        : "Filled " + filled + " cell"
                                + (filled == 1 ? "" : "s") + ".",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /** One NodeDto per cell: id = r*cols+c, value = current cell value. */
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

    /** Parses "1,1,1;1,0,1" into an int matrix (2..6 x 2..6), or null. */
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
