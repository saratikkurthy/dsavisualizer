package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Spiral generation (Phase 34, Matrices v6): LeetCode
 * 59 — fill an n x n grid with 1..n^2 in spiral order.
 * Walk the current ring clockwise — top row left to
 * right, right column top to bottom, bottom row right
 * to left, left column bottom to top — then shrink the
 * bounds and repeat on the inner ring.
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = one NodeDto per cell (id = r*cols+c,
 * {@code value} = the placed number, 0 = not yet
 * placed, {@code label} = "r,c"), no {@code edges}
 * (null); LINE_BUILD = 2, LINE_STEP = 3, LINE_FINAL =
 * 0. Build (line 2): {@code data} = [0] (cells placed
 * so far). One line-3 Step per cell placed:
 * {@code data} = [r, c, value], {@code highlight} =
 * [cell]. Final (line 0): {@code data} = [n*n].</p>
 *
 * <p>Demo n = 4. Grid: [[1,2,3,4],[12,13,14,5],
 * [11,16,15,6],[10,9,8,7]]; first cell (0,0,1), last
 * (2,1,16). Trace: build + 16 cells + final = 18
 * steps.</p>
 *
 * <p>The controller validates the input (value = n,
 * 2..6); this method guards against bad input anyway
 * with a single "empty" Step.</p>
 */
@Service
public class SpiralGenService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /** Generates the spiral matrix of size {@code value}. */
    public List<Step> spiralGen(Integer value) {
        List<Step> steps = new ArrayList<>();
        if (value == null || value < 2 || value > 6) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Spiral generation needs a size "
                            + "(value) between 2 and 6.",
                    LINE_FINAL));
            return steps;
        }
        int n = value;
        int[][] grid = new int[n][n];
        steps.add(new Step(List.of(0), List.of(), List.of(),
                List.of(), "Fill a " + n + "x" + n + " grid in "
                        + "spiral order.",
                LINE_BUILD, snapshot(grid), null));
        int val = 1;
        int top = 0;
        int bottom = n - 1;
        int left = 0;
        int right = n - 1;
        while (val <= n * n) {
            for (int c = left; c <= right; c++) {
                val = place(grid, top, c, val, steps);
            }
            top++;
            for (int r = top; r <= bottom; r++) {
                val = place(grid, r, right, val, steps);
            }
            right--;
            if (top <= bottom) {
                for (int c = right; c >= left; c--) {
                    val = place(grid, bottom, c, val, steps);
                }
                bottom--;
            }
            if (left <= right) {
                for (int r = bottom; r >= top; r--) {
                    val = place(grid, r, left, val, steps);
                }
                left++;
            }
        }
        steps.add(new Step(List.of(n * n), List.of(), List.of(),
                List.of(), "Spiral complete: " + (n * n)
                        + " cells filled.",
                LINE_FINAL, snapshot(grid), null));
        return steps;
    }

    /** Places one value and emits its Step; returns the next value. */
    private int place(int[][] grid, int r, int c, int val,
                      List<Step> steps) {
        grid[r][c] = val;
        int cols = grid[0].length;
        steps.add(new Step(List.of(r, c, val),
                List.of(r * cols + c), List.of(), List.of(),
                "Place " + val + " at (" + r + "," + c + ").",
                LINE_STEP, snapshot(grid), null));
        return val + 1;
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
}
