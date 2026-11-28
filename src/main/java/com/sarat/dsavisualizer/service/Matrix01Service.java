package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 01 Matrix (Phase 32, Matrices v4): LeetCode 542 —
 * for every cell, the distance to the nearest 0.
 * Multi-source BFS seeded with every 0 cell in
 * row-major order at distance 0; each 1 cell gets
 * 1 + the distance of the cell that first reaches it.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the INPUT 0/1 value — it never
 * mutates, {@code label} = "r,c"), no {@code edges}
 * (null); LINE_BUILD = 2, LINE_STEP = 3, LINE_FINAL =
 * 0. Neighbour order is up, right, down, left (pinned).
 * Step shape: build (line 2, {@code data} = [0], the
 * seeded zeros) + one step per settled 1 cell (line 3,
 * {@code data} = [r, c, dist], {@code highlight} =
 * [cell], {@code sorted} = [settled cells so far, in
 * settle order] — the Maximal Square precedent: the
 * frontend accumulates distances from {@code data}) +
 * final (line 0, {@code data} = the flat distance
 * matrix in row-major order).</p>
 *
 * <p>Demo grid "0,0,0;0,1,0;1,1,1" (3x3). Settle order
 * (cell id, dist): (4,1), (6,1), (8,1), (7,2).
 * Distances [[0,0,0],[0,1,0],[1,2,1]]. Trace: 1 build
 * + 4 settles + final = 6 steps.</p>
 *
 * <p>The controller validates the input (a binary
 * matrix, 2..6 rows and 2..6 columns, at least one 0);
 * this method guards against bad input anyway with a
 * single "empty" Step.</p>
 */
@Service
public class Matrix01Service {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;
    private static final int[][] DIRS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    /** Nearest-0 distances for the binary matrix in {@code word}. */
    public List<Step> matrix01(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || !isBinary(matrix)
                || !hasZero(matrix)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "01 matrix needs a binary matrix "
                            + "as \"a,b,c;d,e,f\" (2..6 rows and "
                            + "columns, 0s and 1s) with at least "
                            + "one 0.",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        int[][] dist = new int[rows][cols];
        Deque<int[]> queue = new ArrayDeque<>();
        int zeros = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (matrix[r][c] == 0) {
                    dist[r][c] = 0;
                    queue.add(new int[]{r, c});
                    zeros++;
                } else {
                    dist[r][c] = -1;
                }
            }
        }
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Seed the BFS with all " + zeros + " zero cells at "
                        + "distance 0.",
                LINE_BUILD, snapshot(matrix), null));
        List<Integer> settled = new ArrayList<>();
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : DIRS) {
                int nr = cell[0] + d[0];
                int nc = cell[1] + d[1];
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && dist[nr][nc] == -1) {
                    dist[nr][nc] = dist[cell[0]][cell[1]] + 1;
                    int id = nr * cols + nc;
                    settled.add(id);
                    steps.add(new Step(
                            List.of(nr, nc, dist[nr][nc]),
                            List.of(id), List.of(),
                            new ArrayList<>(settled),
                            "Cell (" + nr + "," + nc
                                    + ") is distance " + dist[nr][nc]
                                    + " from the nearest 0.",
                            LINE_STEP, snapshot(matrix), null));
                    queue.add(new int[]{nr, nc});
                }
            }
        }
        List<Integer> flat = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                flat.add(dist[r][c]);
            }
        }
        steps.add(new Step(flat, List.of(), List.of(),
                new ArrayList<>(settled),
                "All distances settled.",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /** True when every cell is 0 or 1. */
    private boolean isBinary(int[][] matrix) {
        for (int[] row : matrix) {
            for (int v : row) {
                if (v != 0 && v != 1) {
                    return false;
                }
            }
        }
        return true;
    }

    /** True when at least one cell is 0. */
    private boolean hasZero(int[][] matrix) {
        for (int[] row : matrix) {
            for (int v : row) {
                if (v == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One NodeDto per cell: id = r*cols+c, value = input 0/1. */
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

    /** Parses "0,0,0;0,1,0" into an int matrix (2..6 x 2..6), or null. */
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
