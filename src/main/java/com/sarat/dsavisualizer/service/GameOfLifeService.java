package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Game of Life (Phase 33, Matrices v5): one generation
 * of Conway's cellular automaton (LeetCode 289). Every
 * cell looks at its 8 Moore neighbours (out-of-bounds
 * counts as dead): a live cell survives with 2 or 3
 * live neighbours, a dead cell is born with exactly 3.
 * All cells update simultaneously, so the trace walks
 * the current generation cell by cell (row-major)
 * computing each next state, and only the final Step
 * shows the next generation.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the cell's 0/1 state, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. Step shape: build
 * (line 2, {@code data} = [live cells]) + one step per
 * cell (line 3, {@code data} = [r, c, liveNeighbors,
 * nextState], {@code highlight} = [cell], nodes = the
 * CURRENT generation) + final (line 0, {@code data} =
 * [live cells next generation], nodes = the NEXT
 * generation).</p>
 *
 * <p>Demo grid "0,1,0,0;0,1,0,0;0,1,0,0;0,0,0,0" (4x4):
 * a vertical blinker in column 1. One generation turns
 * it into a horizontal blinker in row 1 — births at
 * (1,0) and (1,2), deaths at (0,1) and (2,1). Trace:
 * 1 build + 16 cells + final = 18 steps.</p>
 *
 * <p>The controller validates the input (a binary
 * matrix, 2..6 rows and 2..6 columns); this method
 * guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class GameOfLifeService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /** Computes one generation of the binary matrix in {@code word}. */
    public List<Step> gameOfLife(String word) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || !isBinary(matrix)) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Game of life needs a binary "
                            + "matrix as \"a,b,c;d,e,f\" (2..6 rows "
                            + "and columns, 0s and 1s).",
                    LINE_FINAL));
            return steps;
        }
        int rows = matrix.length;
        int cols = matrix[0].length;
        steps.add(new Step(List.of(liveCount(matrix)), List.of(),
                List.of(), List.of(),
                "One generation of the " + rows + "x" + cols
                        + " board: check every cell's neighbours.",
                LINE_BUILD, snapshot(matrix), null));
        int[][] next = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int neighbours = liveNeighbors(matrix, r, c);
                boolean alive = matrix[r][c] == 1;
                int nextState = (alive && (neighbours == 2
                        || neighbours == 3))
                        || (!alive && neighbours == 3) ? 1 : 0;
                next[r][c] = nextState;
                String fate;
                if (alive && nextState == 1) {
                    fate = "survives";
                } else if (alive) {
                    fate = "dies";
                } else if (nextState == 1) {
                    fate = "is born";
                } else {
                    fate = "stays dead";
                }
                steps.add(new Step(
                        List.of(r, c, neighbours, nextState),
                        List.of(r * cols + c), List.of(), List.of(),
                        "Cell (" + r + "," + c + ") has " + neighbours
                                + " live neighbours: it " + fate + ".",
                        LINE_STEP, snapshot(matrix), null));
            }
        }
        steps.add(new Step(List.of(liveCount(next)), List.of(),
                List.of(), List.of(),
                "Next generation: " + liveCount(next)
                        + " live cells.",
                LINE_FINAL, snapshot(next), null));
        return steps;
    }

    /** Live (1) neighbours among the 8 Moore neighbours. */
    private int liveNeighbors(int[][] matrix, int r, int c) {
        int rows = matrix.length;
        int cols = matrix[0].length;
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) {
                    continue;
                }
                int nr = r + dr;
                int nc = c + dc;
                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && matrix[nr][nc] == 1) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Number of live (1) cells. */
    private int liveCount(int[][] matrix) {
        int count = 0;
        for (int[] row : matrix) {
            for (int v : row) {
                if (v == 1) {
                    count++;
                }
            }
        }
        return count;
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
