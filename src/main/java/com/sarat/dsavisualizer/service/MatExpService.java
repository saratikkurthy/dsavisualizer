package com.sarat.dsavisualizer.service;

import com.sarat.dsavisualizer.model.NodeDto;
import com.sarat.dsavisualizer.model.Step;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Matrix exponentiation (Phase 34, Matrices v6):
 * binary exponentiation of a 2x2 matrix. Keep a result
 * (starting at the identity) and a base (starting at
 * M); read the exponent's bits from least significant
 * up: when a bit is 1, multiply the result by the
 * current base; then square the base for the next bit.
 * For M = [[1,1],[1,0]] the result's corner is a
 * Fibonacci number: M^10 = [[89,55],[55,34]].
 *
 * <p>Matrix conventions from Search2dService:
 * {@code nodes} = the 4 result cells (id = r*2+c,
 * {@code value} = the result cell, {@code label} =
 * "r,c"), no {@code edges} (null); LINE_BUILD = 2,
 * LINE_STEP = 3, LINE_FINAL = 0. {@code table} is the
 * result matrix (2x2) and {@code aux} is the base
 * matrix flattened [b00,b01,b10,b11]. Build (line 2):
 * result = identity, aux = M, {@code data} = [n, 0].
 * One line-3 Step per exponent bit (LSB first):
 * {@code data} = [exponentRemaining, bit ? 1 : 0],
 * table/aux = result/base AFTER the multiply (when
 * bit = 1) and BEFORE squaring the base. Final (line
 * 0): {@code data} = [0, 0], table = the result.</p>
 *
 * <p>Demo "1,1;1,0", n = 10. Bits (10,0): result I,
 * base M. (5,1): result [[2,1],[1,1]], base
 * [[2,1],[1,1]]. (2,0): result [[2,1],[1,1]], base
 * [[5,3],[3,2]]. (1,1): result [[89,55],[55,34]],
 * base [[34,21],[21,13]]. Trace: build + 4 bits +
 * final = 6 steps.</p>
 *
 * <p>The controller validates the input (a 2x2 matrix
 * with values -9..9, exponent 0..12); this method
 * guards against bad input anyway with a single
 * "empty" Step.</p>
 */
@Service
public class MatExpService {

    private static final int LINE_BUILD = 2;
    private static final int LINE_STEP = 3;
    private static final int LINE_FINAL = 0;

    /**
     * Raises the 2x2 matrix in {@code word} to the
     * power {@code value} (the exponent).
     */
    public List<Step> matExp(String word, Integer value) {
        List<Step> steps = new ArrayList<>();
        int[][] matrix = parseMatrix(word);
        if (matrix == null || value == null
                || value < 0 || value > 12) {
            steps.add(new Step(List.of(), List.of(), List.of(),
                    List.of(), "Matrix exponentiation needs a "
                            + "2x2 matrix as \"a,b;c,d\" (values "
                            + "-9..9) and an exponent 0..12.",
                    LINE_FINAL));
            return steps;
        }
        int exponent = value;
        int[][] result = {{1, 0}, {0, 1}};
        int[][] base = copy(matrix);
        int[][] lastBase = copy(base);
        steps.add(expStep(result, base, List.of(exponent, 0),
                "Raise M to the power " + exponent
                        + ": result starts at the identity.",
                LINE_BUILD));
        int e = exponent;
        while (e > 0) {
            int bit = e & 1;
            if (bit == 1) {
                result = multiply(result, base);
            }
            lastBase = copy(base);
            steps.add(expStep(result, base, List.of(e, bit),
                    "Bit of " + e + " is " + bit + (bit == 1
                            ? ": result = result * base."
                            : ": result unchanged, square base."),
                    LINE_STEP));
            base = multiply(base, base);
            e >>= 1;
        }
        steps.add(expStep(result, lastBase, List.of(0, 0),
                "M^" + exponent + " = " + matrixText(result) + ".",
                LINE_FINAL));
        return steps;
    }

    /** 2x2 matrix product. */
    private int[][] multiply(int[][] a, int[][] b) {
        return new int[][]{
                {a[0][0] * b[0][0] + a[0][1] * b[1][0],
                        a[0][0] * b[0][1] + a[0][1] * b[1][1]},
                {a[1][0] * b[0][0] + a[1][1] * b[1][0],
                        a[1][0] * b[0][1] + a[1][1] * b[1][1]}};
    }

    /** Deep copy of a 2x2 matrix. */
    private int[][] copy(int[][] matrix) {
        return new int[][]{
                {matrix[0][0], matrix[0][1]},
                {matrix[1][0], matrix[1][1]}};
    }

    /** "[[89, 55], [55, 34]]" for messages. */
    private String matrixText(int[][] matrix) {
        return "[[" + matrix[0][0] + ", " + matrix[0][1] + "], ["
                + matrix[1][0] + ", " + matrix[1][1] + "]]";
    }

    /** One mat-exp Step: result in table + nodes, base in aux. */
    private Step expStep(int[][] result, int[][] base,
                         List<Integer> data, String message,
                         int line) {
        Step step = new Step(new ArrayList<>(data), List.of(),
                List.of(), List.of(), message, line,
                snapshot(result), null);
        List<List<Integer>> table = new ArrayList<>();
        for (int r = 0; r < 2; r++) {
            List<Integer> row = new ArrayList<>();
            for (int c = 0; c < 2; c++) {
                row.add(result[r][c]);
            }
            table.add(row);
        }
        step.setTable(table);
        step.setAux(List.of(base[0][0], base[0][1],
                base[1][0], base[1][1]));
        return step;
    }

    /** One NodeDto per result cell: id = r*2+c, value = cell. */
    private static List<NodeDto> snapshot(int[][] matrix) {
        List<NodeDto> nodes = new ArrayList<>();
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 2; c++) {
                NodeDto dto = new NodeDto(r * 2 + c, matrix[r][c], 0, 0);
                dto.setLabel(r + "," + c);
                nodes.add(dto);
            }
        }
        return nodes;
    }

    /** Parses "1,1;1,0" into a 2x2 matrix (values -9..9), or null. */
    private int[][] parseMatrix(String word) {
        if (word == null || word.isBlank()) {
            return null;
        }
        String[] rows = word.trim().split(";", -1);
        if (rows.length != 2) {
            return null;
        }
        int[][] result = new int[2][2];
        for (int i = 0; i < 2; i++) {
            String[] cells = rows[i].trim().split(",", -1);
            if (cells.length != 2) {
                return null;
            }
            try {
                for (int j = 0; j < 2; j++) {
                    int v = Integer.parseInt(cells[j].trim());
                    if (v < -9 || v > 9) {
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
