package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Rotting Oranges (Phase 32, Matrices v4): LeetCode
 * 994 — every minute, each rotten orange (2) rots its
 * fresh (1) neighbours; empty cells (0) block the rot.
 * How many minutes until no fresh orange remains, or
 * -1 when some can never rot? Multi-source BFS seeded
 * with every rotten cell in row-major order; the
 * minute is the BFS layer at which a fresh orange is
 * first reached.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Neighbour order is
 * up, right, down, left (pinned). {@code nodes.value}
 * MUTATES: each Step's nodes show the grid after that
 * rot (the Set Zeroes precedent). Step shape: build
 * (line 2, {@code data} = [0]) + one step per rotted
 * orange (line 3, {@code highlight} = [cell],
 * {@code data} = [minute]) + final (line 0,
 * {@code data} = [minutes], or [-1] when a fresh
 * orange can never rot; the final grid).</p>
 *
 * <p>Demo grid "2,1,1;1,1,0;0,1,1" (3x3). Rot order
 * (cell id, minute): (1,1), (3,1), (2,2), (4,2),
 * (7,3), (8,4) — 4 minutes. Trace: 1 build + 6 rots +
 * final = 8 steps.</p>
 *
 * <p>The controller validates the input (a matrix of
 * 2..6 rows and 2..6 columns, values in {0, 1, 2});
 * this method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class RottingService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;
    private static final int[][] DIRS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    /** Rotting-oranges BFS on the matrix in {@code word}. */
    public List<Step> rotting(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || !isValidValues(matrix)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Rotting oranges needs a matrix as "
                            + "\"a,b,c;d,e,f\" (2..6 rows and "
                            + "columns, values 0, 1 or 2).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        Deque<int[]> queue = new ArrayDeque<>();
        int fresh = 0;
        int rotten = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (matrix[r][c] == 2) {
                    queue.add(new int[]{r, c, 0});
                    rotten++;
                } else if (matrix[r][c] == 1) {
                    fresh++;
                }
            }
        }
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Seed the BFS with all " + rotten + " rotten "
                        + "oranges at minute 0 (" + fresh + " fresh).",
                LINE_BUILD, snapshot(matrix), null));
        int minutes = 0;
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int nr = cell[0] + d[0];
                int nc = cell[1] + d[1];
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && matrix[nr][nc] == 1) {
                    matrix[nr][nc] = 2;
                    fresh--;
                    minutes = cell[2] + 1;
                    steps.add(new Step(List.of(minutes),
                            List.of(nr * cols + nc), List.of(),
                            List.of(),
                            "Minute " + minutes + ": (" + nr + ","
                                    + nc + ") rots.",
                            LINE_STEP, snapshot(matrix), null));
                    queue.add(new int[]{nr, nc, minutes});
                }
            }
        }
        int answer = fresh == 0 ? minutes : -1;
        steps.add(new Step(List.of(answer), List.of(), List.of(),
                List.of(),
                answer < 0
                        ? "Some fresh oranges can never rot: -1."
                        : "All oranges rotten in " + answer
                                + " minute" + (answer == 1 ? "" : "s")
                                + ".",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /** True when every cell is 0, 1 or 2. */
    private boolean isValidValues(int[][] matrix) {
        for (int[] row : matrix) {
            for (int v : row) {
                if (v < 0 || v > 2) {
                    return false;
                }
            }
        }
        return true;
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

    /** Parses "2,1,1;1,1,0" into an int matrix (2..6 x 2..6), or null. */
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
