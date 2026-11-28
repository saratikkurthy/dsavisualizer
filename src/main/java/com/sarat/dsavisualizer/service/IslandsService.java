package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Number of Islands (Phase 32, Matrices v4): LeetCode
 * 200 — count the connected groups of 1s (land) in a
 * binary grid. Scan the grid in row-major order; every
 * unvisited land cell starts a new island and a DFS
 * floods the whole island, marking cells visited.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the input 0/1 value, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Neighbour order is
 * up, right, down, left (pinned, matching Word Search).
 * Step shape: build (line 2, {@code data} = [0]) + one
 * step per visited land cell (line 3, {@code data} =
 * [island number], {@code highlight} = [cell],
 * {@code sorted} = [visited cells so far, in visit
 * order]) + final (line 0, {@code data} = [island
 * count], {@code sorted} = all land cells in visit
 * order).</p>
 *
 * <p>Demo grid "1,1,0,0,0;1,1,0,0,1;0,0,0,1,1;0,0,0,0,0"
 * (4x5). Island 1 visits cells 0, 1, 6, 5; island 2
 * visits 9, 14, 13 (cell ids r*5+c). Trace: 1 build +
 * 7 visits + final = 9 steps, 2 islands.</p>
 *
 * <p>The controller validates the input (a binary
 * matrix, 2..6 rows and 2..6 columns); this method
 * guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class IslandsService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;
    private static final int[][] DIRS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    /** Counts islands in the binary matrix in {@code word}. */
    public List<Step> islands(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || !isBinary(matrix)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Number of islands needs a binary "
                            + "matrix as \"a,b,c;d,e,f\" (2..6 rows "
                            + "and columns, 0s and 1s).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(),
                "Count the islands in the " + rows + "x" + cols
                        + " grid: DFS from each unvisited land cell.",
                LINE_BUILD, snapshot(matrix), null));
        boolean[][] visited = new boolean[rows][cols];
        List<Integer> visitedCells = new ArrayList<>();
        int count = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (matrix[r][c] == 1 && !visited[r][c]) {
                    count++;
                    dfs(matrix, visited, r, c, count, visitedCells,
                            steps);
                }
            }
        }
        steps.add(new Step(List.of(count), List.of(), List.of(),
                new ArrayList<>(visitedCells),
                "Found " + count + " island" + (count == 1 ? "" : "s")
                        + ".",
                LINE_FINAL, snapshot(matrix), null));
        return steps;
    }

    /** Depth-first flood of one island, emitting a Step per cell. */
    private void dfs(int[][] matrix, boolean[][] visited, int r, int c,
                     int island, List<Integer> visitedCells,
                     List<Step> steps) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        visited[r][c] = true;
        int cell = r * cols + c;
        visitedCells.add(cell);
        steps.add(new Step(List.of(island), List.of(cell), List.of(),
                new ArrayList<>(visitedCells),
                "Visit (" + r + "," + c + "): island " + island + ".",
                LINE_STEP, snapshot(matrix), null));
        for (int[] d : DIRS) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                    && matrix[nr][nc] == 1 && !visited[nr][nc]) {
                dfs(matrix, visited, nr, nc, island, visitedCells,
                        steps);
            }
        }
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
