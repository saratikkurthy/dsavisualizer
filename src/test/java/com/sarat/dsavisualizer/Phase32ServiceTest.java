package com.sarat.dsavisualizer;

import com.sarat.dsavisualizer.controller.HomeController;
import com.sarat.dsavisualizer.controller.VisualizationController;
import com.sarat.dsavisualizer.model.Step;
import com.sarat.dsavisualizer.model.TraceRequest;
import com.sarat.dsavisualizer.service.ArborescenceService;
import com.sarat.dsavisualizer.service.DiameterService;
import com.sarat.dsavisualizer.service.EulerianService;
import com.sarat.dsavisualizer.service.FloodFillService;
import com.sarat.dsavisualizer.service.GomoryHuService;
import com.sarat.dsavisualizer.service.IslandsService;
import com.sarat.dsavisualizer.service.LcaService;
import com.sarat.dsavisualizer.service.Matrix01Service;
import com.sarat.dsavisualizer.service.PathSumService;
import com.sarat.dsavisualizer.service.PushRelabelService;
import com.sarat.dsavisualizer.service.RottingService;
import com.sarat.dsavisualizer.service.SubtreeQueriesService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 32 service tests. Push-Relabel tests check the
 * Dinic-network demo (22 steps: build + 12 pushes + 8
 * relabels + final, max flow 19, final flow
 * [10,9,0,4,6,9,9,5,10], final heights [6,3,7,1,2,0]).
 * Edmonds tests check the demo (9 steps, chosen edge
 * indices [2,4,5] as single-element mstEdges lists,
 * total 13, cycle highlights [1,2] and [1,2,3]).
 * Gomory-Hu tests check the Stoer-Wagner-graph demo (5
 * steps, cuts 5/8/5, tree (0,1,5),(1,2,8),(2,3,5)).
 * Eulerian tests check the demo (8 steps, circuit
 * [0,1,2,3,4,2,0]) and an open trail. Islands (9 steps,
 * 2 islands, visit order 0,1,6,5,9,14,13), Flood Fill
 * (12 steps, fill order 5,1,4,2,0,8,3,7,11,10), 01
 * Matrix (6 steps, settles (4,1),(6,1),(8,1),(7,2),
 * distances [[0,0,0],[0,1,0],[1,2,1]]) and Rotting
 * Oranges (8 steps, 4 minutes, rots (1,1),(3,1),(2,2),
 * (4,2),(7,3),(8,4)) check their demos. The four tree
 * services share the demo tree (edges (0,1),(0,2),
 * (1,3),(1,4),(2,5),(2,6),(4,7), values
 * [5,3,8,2,4,1,6,7], leaf-slot x [1.5,0.5,2.5,0,1,2,3,1]):
 * LCA (8 steps, LCA(7,3)=1), Diameter (18 steps, 5,
 * path [7,4,1,0,2,5]), Path-Sum (10 steps, target 14,
 * found [[0,2,5]]), Subtree Queries (10 steps, sums
 * [36,16,15,2,11,1,6,7]). The 400 tests call the
 * controller endpoints directly — the controller is
 * built with nulls for the other services because the
 * validators 400 before any service is touched (the
 * Phase 16 precedent).
 */
class Phase32ServiceTest {

    private final PushRelabelService pushRelabelService =
            new PushRelabelService();
    private final ArborescenceService arborescenceService =
            new ArborescenceService();
    private final GomoryHuService gomoryHuService =
            new GomoryHuService();
    private final EulerianService eulerianService =
            new EulerianService();
    private final IslandsService islandsService = new IslandsService();
    private final FloodFillService floodFillService =
            new FloodFillService();
    private final Matrix01Service matrix01Service =
            new Matrix01Service();
    private final RottingService rottingService = new RottingService();
    private final LcaService lcaService = new LcaService();
    private final DiameterService diameterService =
            new DiameterService();
    private final PathSumService pathSumService = new PathSumService();
    private final SubtreeQueriesService subtreeQueriesService =
            new SubtreeQueriesService();

    static final List<List<Integer>> DINIC_EDGES = List.of(
            List.of(0, 1, 10), List.of(0, 2, 10), List.of(1, 2, 2),
            List.of(1, 3, 4), List.of(1, 4, 8), List.of(2, 4, 9),
            List.of(3, 5, 10), List.of(4, 3, 6), List.of(4, 5, 10));
    static final List<List<Integer>> ARB_EDGES = List.of(
            List.of(0, 1, 10), List.of(1, 2, 1), List.of(2, 1, 1),
            List.of(2, 3, 5), List.of(3, 2, 4), List.of(0, 3, 8),
            List.of(1, 3, 3));
    static final List<List<Integer>> SW_EDGES = List.of(
            List.of(0, 1, 3), List.of(0, 2, 2), List.of(1, 2, 4),
            List.of(1, 3, 2), List.of(2, 3, 3));
    static final List<List<Integer>> EULER_EDGES = List.of(
            List.of(0, 1), List.of(1, 2), List.of(2, 0),
            List.of(2, 3), List.of(3, 4), List.of(4, 2));
    static final String ISLANDS_MATRIX =
            "1,1,0,0,0;1,1,0,0,1;0,0,0,1,1;0,0,0,0,0";
    static final String FLOOD_MATRIX = "1,1,1,1;1,1,0,1;1,0,1,1";
    static final String MATRIX01_MATRIX = "0,0,0;0,1,0;1,1,1";
    static final String ROTTING_MATRIX = "2,1,1;1,1,0;0,1,1";
    static final List<List<Integer>> TREE_EDGES = List.of(
            List.of(0, 1), List.of(0, 2), List.of(1, 3),
            List.of(1, 4), List.of(2, 5), List.of(2, 6),
            List.of(4, 7));
    static final List<Integer> TREE_VALUES =
            List.of(5, 3, 8, 2, 4, 1, 6, 7);

    static VisualizationController controller() {
        return new VisualizationController(
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, null, null, null,
                new PushRelabelService(), new ArborescenceService(),
                new GomoryHuService(), new EulerianService(),
                new IslandsService(), new FloodFillService(),
                new Matrix01Service(), new RottingService(),
                new LcaService(), new DiameterService(),
                new PathSumService(), new SubtreeQueriesService());
    }

    static TraceRequest graphRequest(List<List<Integer>> edges,
                                     Integer start, Integer target) {
        TraceRequest request = new TraceRequest();
        request.setGraphEdges(edges);
        request.setStart(start);
        request.setTarget(target);
        return request;
    }

    static TraceRequest graphRequest(List<List<Integer>> edges) {
        TraceRequest request = new TraceRequest();
        request.setGraphEdges(edges);
        return request;
    }

    static TraceRequest wordRequest(String word) {
        TraceRequest request = new TraceRequest();
        request.setWord(word);
        return request;
    }

    static List<Integer> ints(int... values) {
        List<Integer> out = new ArrayList<>();
        for (int v : values) {
            out.add(v);
        }
        return out;
    }

    static List<Integer> nodeValues(Step step) {
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < step.getNodes().size(); i++) {
            values.add(step.getNodes().get(i).getValue());
        }
        return values;
    }

    // ---- Push-Relabel ----

    @Test
    void pushRelabelDemoStepCountAndLines() {
        List<Step> steps = pushRelabelService.pushRelabel(
                DINIC_EDGES, 0, 5);
        assertEquals(22, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(0, steps.get(21).getLine());
        int pushes = 0;
        int relabels = 0;
        for (int i = 1; i < 21; i++) {
            if (steps.get(i).getLine() == 3) {
                pushes++;
            } else if (steps.get(i).getLine() == 4) {
                relabels++;
            }
        }
        assertEquals(12, pushes);
        assertEquals(8, relabels);
    }

    @Test
    void pushRelabelBuildAndFinal() {
        List<Step> steps = pushRelabelService.pushRelabel(
                DINIC_EDGES, 0, 5);
        assertEquals(Arrays.asList(10, 10, 0, 0, 0, 0, 0, 0, 0),
                steps.get(0).getData());
        assertEquals(List.of(6, 0, 0, 0, 0, 0), steps.get(0).getAux());
        assertEquals(Arrays.asList(10, 9, 0, 4, 6, 9, 9, 5, 10),
                steps.get(21).getData());
        assertEquals(List.of(6, 3, 7, 1, 2, 0), steps.get(21).getAux());
        assertTrue(steps.get(21).getMessage().contains("19"));
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(9, steps.get(0).getEdges().size());
        for (int i = 0; i < 6; i++) {
            assertNull(steps.get(0).getNodes().get(i).getLabel());
        }
    }

    @Test
    void pushRelabelEdgeCases() {
        List<Step> small = pushRelabelService.pushRelabel(
                List.of(List.of(0, 1, 5), List.of(1, 2, 3)), 0, 2);
        assertTrue(small.get(small.size() - 1).getMessage()
                .contains("3"));
        assertEquals(List.of(3, 3),
                small.get(small.size() - 1).getData());
        assertEquals(1, pushRelabelService.pushRelabel(null, 0, 5)
                .size());
        List<Step> bad = pushRelabelService.pushRelabel(
                DINIC_EDGES, 9, 5);
        assertEquals(1, bad.size());
        assertTrue(bad.get(0).getMessage()
                .contains("Source and sink must be nodes"));
    }

    // ---- Edmonds' arborescence ----

    @Test
    void arborescenceDemoSteps() {
        List<Step> steps = arborescenceService.arborescence(
                ARB_EDGES, 0);
        assertEquals(9, steps.size());
        int[] lines = {2, 3, 4, 3, 4, 3, 5, 5, 0};
        int[][] data = {{0}, {5}, {5}, {7}, {7}, {8}, {12}, {13}, {13}};
        for (int i = 0; i < 9; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
            assertEquals(ints(data[i]), steps.get(i).getData());
        }
    }

    @Test
    void arborescenceSelections() {
        List<Step> steps = arborescenceService.arborescence(
                ARB_EDGES, 0);
        assertEquals(List.of(), steps.get(0).getMstEdges());
        assertEquals(List.of(List.of(1), List.of(2), List.of(6)),
                steps.get(1).getMstEdges());
        assertEquals(List.of(List.of(1), List.of(2), List.of(6)),
                steps.get(2).getMstEdges());
        assertEquals(List.of(List.of(4), List.of(6)),
                steps.get(3).getMstEdges());
        assertEquals(List.of(List.of(4), List.of(6)),
                steps.get(4).getMstEdges());
        assertEquals(List.of(List.of(5)), steps.get(5).getMstEdges());
        assertEquals(List.of(List.of(4), List.of(5)),
                steps.get(6).getMstEdges());
        assertEquals(List.of(List.of(2), List.of(4), List.of(5)),
                steps.get(7).getMstEdges());
        assertEquals(List.of(List.of(2), List.of(4), List.of(5)),
                steps.get(8).getMstEdges());
        assertTrue(steps.get(8).getMessage().contains("13"));
    }

    @Test
    void arborescenceCyclesAndGraph() {
        List<Step> steps = arborescenceService.arborescence(
                ARB_EDGES, 0);
        assertEquals(List.of(1, 2), steps.get(2).getHighlight());
        assertEquals(List.of(1, 2, 3), steps.get(4).getHighlight());
        assertEquals(4, steps.get(0).getNodes().size());
        assertEquals(7, steps.get(0).getEdges().size());
        assertEquals(10, steps.get(0).getEdges().get(0).getWeight());
    }

    @Test
    void arborescenceEdgeCases() {
        List<Step> two = arborescenceService.arborescence(
                List.of(List.of(0, 1, 5)), 0);
        assertEquals(3, two.size());
        assertEquals(List.of(List.of(0)), two.get(2).getMstEdges());
        assertEquals(List.of(5), two.get(2).getData());
        List<Step> unreachable = arborescenceService.arborescence(
                List.of(List.of(0, 1, 5), List.of(2, 3, 5)), 0);
        assertEquals(1, unreachable.size());
        assertEquals(1, arborescenceService.arborescence(
                ARB_EDGES, null).size());
        assertEquals(1, arborescenceService.arborescence(
                ARB_EDGES, 9).size());
    }

    // ---- Gomory-Hu ----

    @Test
    void gomoryHuDemoSteps() {
        List<Step> steps = gomoryHuService.gomoryHu(SW_EDGES);
        assertEquals(5, steps.size());
        int[] lines = {2, 3, 3, 3, 0};
        int[][] data = {{0}, {5}, {8}, {5}, {5}};
        for (int i = 0; i < 5; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
            assertEquals(ints(data[i]), steps.get(i).getData());
        }
    }

    @Test
    void gomoryHuCutsAndTree() {
        List<Step> steps = gomoryHuService.gomoryHu(SW_EDGES);
        assertEquals(1, steps.get(0).getNodes().size());
        assertEquals("0,1,2,3", steps.get(0).getNodes().get(0)
                .getLabel());
        assertEquals(0, steps.get(0).getEdges().size());
        assertEquals(List.of(0, 1), steps.get(1).getHighlight());
        assertEquals(List.of(0), steps.get(1).getSorted());
        assertEquals(2, steps.get(1).getNodes().size());
        assertNull(steps.get(1).getNodes().get(0).getLabel());
        assertEquals("1,2,3", steps.get(1).getNodes().get(1)
                .getLabel());
        assertEquals(List.of(1, 2), steps.get(2).getHighlight());
        assertEquals(List.of(1), steps.get(2).getSorted());
        assertEquals(List.of(2, 3), steps.get(3).getHighlight());
        assertEquals(List.of(2), steps.get(3).getSorted());
        assertEquals(4, steps.get(4).getNodes().size());
        assertEquals(3, steps.get(4).getEdges().size());
        assertEquals(0, steps.get(4).getEdges().get(0).getFrom());
        assertEquals(1, steps.get(4).getEdges().get(0).getTo());
        assertEquals(5, steps.get(4).getEdges().get(0).getWeight());
        assertEquals(1, steps.get(4).getEdges().get(1).getFrom());
        assertEquals(2, steps.get(4).getEdges().get(1).getTo());
        assertEquals(8, steps.get(4).getEdges().get(1).getWeight());
        assertEquals(2, steps.get(4).getEdges().get(2).getFrom());
        assertEquals(3, steps.get(4).getEdges().get(2).getTo());
        assertEquals(5, steps.get(4).getEdges().get(2).getWeight());
        assertEquals(List.of(0, 1), steps.get(4).getHighlight());
    }

    @Test
    void gomoryHuEdgeCases() {
        List<Step> two = gomoryHuService.gomoryHu(
                List.of(List.of(0, 1, 7)));
        assertEquals(3, two.size());
        assertEquals(List.of(7), two.get(2).getData());
        assertEquals(List.of(0, 1), two.get(2).getHighlight());
        List<Step> disconnected = gomoryHuService.gomoryHu(
                List.of(List.of(0, 1, 3), List.of(2, 3, 4)));
        assertEquals(1, disconnected.size());
        assertEquals(1, gomoryHuService.gomoryHu(null).size());
    }

    // ---- Eulerian ----

    @Test
    void eulerianDemoSteps() {
        List<Step> steps = eulerianService.eulerian(EULER_EDGES, null);
        assertEquals(8, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        assertEquals(2, steps.get(0).getLine());
        int[][] highlights = {{0, 1}, {1, 2}, {2, 0}, {2, 3},
                {3, 4}, {4, 2}};
        int[][] stacks = {{0, 1}, {0, 1, 2}, {0, 1, 2, 0},
                {0, 1, 2, 3}, {0, 1, 2, 3, 4}, {0, 1, 2, 3, 4, 2}};
        for (int k = 0; k < 6; k++) {
            Step step = steps.get(1 + k);
            assertEquals(3, step.getLine());
            assertEquals(List.of(k), step.getData());
            assertEquals(ints(highlights[k]), step.getHighlight());
            assertEquals(ints(stacks[k]), step.getSorted());
        }
        assertEquals(List.of(0, 1, 2, 3, 4, 2, 0),
                steps.get(7).getData());
        assertEquals(0, steps.get(7).getLine());
        assertNull(steps.get(0).getEdges().get(0).getWeight());
    }

    @Test
    void eulerianOpenTrailAndEdgeCases() {
        List<Step> trail = eulerianService.eulerian(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0),
                List.of(2, 3)), null);
        assertEquals(6, trail.size());
        assertEquals(List.of(2, 1, 0, 2, 3), trail.get(5).getData());
        List<Step> star = eulerianService.eulerian(List.of(
                List.of(0, 1), List.of(0, 2), List.of(0, 3)), null);
        assertEquals(1, star.size());
        List<Step> disconnected = eulerianService.eulerian(List.of(
                List.of(0, 1), List.of(2, 3)), null);
        assertEquals(1, disconnected.size());
        assertEquals(1, eulerianService.eulerian(null, null).size());
        assertEquals(1, eulerianService.eulerian(EULER_EDGES, 9)
                .size());
    }

    // ---- Islands ----

    @Test
    void islandsDemoSteps() {
        List<Step> steps = islandsService.islands(ISLANDS_MATRIX);
        assertEquals(9, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        assertEquals(20, steps.get(0).getNodes().size());
        int[] highlights = {0, 1, 6, 5, 9, 14, 13};
        int[] islandNos = {1, 1, 1, 1, 2, 2, 2};
        for (int k = 0; k < 7; k++) {
            Step step = steps.get(1 + k);
            assertEquals(3, step.getLine());
            assertEquals(List.of(islandNos[k]), step.getData());
            assertEquals(List.of(highlights[k]), step.getHighlight());
        }
        assertEquals(List.of(0, 1, 6, 5), steps.get(4).getSorted());
        assertEquals(List.of(2), steps.get(8).getData());
        assertEquals(List.of(0, 1, 6, 5, 9, 14, 13),
                steps.get(8).getSorted());
    }

    @Test
    void islandsEdgeCases() {
        List<Step> water = islandsService.islands("0,0;0,0");
        assertEquals(2, water.size());
        assertEquals(List.of(0), water.get(1).getData());
        assertEquals(1, islandsService.islands("1,2;0,1").size());
        assertEquals(1, islandsService.islands(null).size());
    }

    // ---- Flood fill ----

    @Test
    void floodFillDemoSteps() {
        List<Step> steps = floodFillService.floodFill(FLOOD_MATRIX,
                List.of(1, 1), 2);
        assertEquals(12, steps.size());
        assertEquals(List.of(1, 1, 1, 1, 1, 1, 0, 1, 1, 0, 1, 1),
                nodeValues(steps.get(0)));
        int[] order = {5, 1, 4, 2, 0, 8, 3, 7, 11, 10};
        for (int k = 0; k < 10; k++) {
            Step step = steps.get(1 + k);
            assertEquals(3, step.getLine());
            assertEquals(List.of(k + 1), step.getData());
            assertEquals(List.of(order[k]), step.getHighlight());
        }
        assertEquals(List.of(10), steps.get(11).getData());
        assertEquals(List.of(2, 2, 2, 2, 2, 2, 0, 2, 2, 0, 2, 2),
                nodeValues(steps.get(11)));
    }

    @Test
    void floodFillEdgeCases() {
        List<Step> same = floodFillService.floodFill(FLOOD_MATRIX,
                List.of(1, 1), 1);
        assertEquals(2, same.size());
        assertEquals(List.of(0), same.get(1).getData());
        assertEquals(1, floodFillService.floodFill(FLOOD_MATRIX,
                List.of(5, 0), 2).size());
        assertEquals(1, floodFillService.floodFill(FLOOD_MATRIX,
                List.of(1, 1), null).size());
        assertEquals(1, floodFillService.floodFill(null,
                List.of(1, 1), 2).size());
    }

    // ---- 01 Matrix ----

    @Test
    void matrix01DemoSteps() {
        List<Step> steps = matrix01Service.matrix01(MATRIX01_MATRIX);
        assertEquals(6, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        int[][] data = {{1, 1, 1}, {2, 0, 1}, {2, 2, 1}, {2, 1, 2}};
        int[] highlights = {4, 6, 8, 7};
        for (int k = 0; k < 4; k++) {
            Step step = steps.get(1 + k);
            assertEquals(3, step.getLine());
            assertEquals(ints(data[k]), step.getData());
            assertEquals(List.of(highlights[k]), step.getHighlight());
        }
        assertEquals(List.of(4, 6, 8, 7), steps.get(4).getSorted());
        assertEquals(List.of(0, 0, 0, 0, 1, 0, 1, 2, 1),
                steps.get(5).getData());
        assertEquals(List.of(0, 0, 0, 0, 1, 0, 1, 1, 1),
                nodeValues(steps.get(5)));
    }

    @Test
    void matrix01EdgeCases() {
        List<Step> zeros = matrix01Service.matrix01("0,0;0,0");
        assertEquals(2, zeros.size());
        assertEquals(List.of(0, 0, 0, 0), zeros.get(1).getData());
        assertEquals(1, matrix01Service.matrix01("1,1;1,1").size());
        assertEquals(1, matrix01Service.matrix01("1,2;0,1").size());
    }

    // ---- Rotting oranges ----

    @Test
    void rottingDemoSteps() {
        List<Step> steps = rottingService.rotting(ROTTING_MATRIX);
        assertEquals(8, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        int[] highlights = {1, 3, 2, 4, 7, 8};
        int[] minutes = {1, 1, 2, 2, 3, 4};
        for (int k = 0; k < 6; k++) {
            Step step = steps.get(1 + k);
            assertEquals(3, step.getLine());
            assertEquals(List.of(minutes[k]), step.getData());
            assertEquals(List.of(highlights[k]), step.getHighlight());
        }
        assertEquals(List.of(4), steps.get(7).getData());
        assertEquals(List.of(2, 2, 2, 2, 2, 0, 0, 2, 2),
                nodeValues(steps.get(7)));
    }

    @Test
    void rottingEdgeCases() {
        List<Step> impossible = rottingService.rotting(
                "2,0,1;1,0,1;0,1,1");
        assertEquals(3, impossible.size());
        assertEquals(List.of(-1), impossible.get(2).getData());
        List<Step> none = rottingService.rotting("2,0;0,2");
        assertEquals(2, none.size());
        assertEquals(List.of(0), none.get(1).getData());
        assertEquals(1, rottingService.rotting("2,3;0,1").size());
    }

    // ---- Tree queries (shared demo tree) ----

    @Test
    void treeLayout() {
        List<Step> steps = diameterService.diameter(TREE_EDGES);
        double[] xs = {1.5, 0.5, 2.5, 0, 1.0, 2, 3, 1};
        int[] ys = {0, 1, 1, 2, 2, 2, 2, 3};
        assertEquals(8, steps.get(0).getNodes().size());
        assertEquals(7, steps.get(0).getEdges().size());
        for (int i = 0; i < 8; i++) {
            assertEquals(Double.valueOf(xs[i]),
                    Double.valueOf(steps.get(0).getNodes().get(i).getX()));
            assertEquals(Double.valueOf(ys[i]),
                    Double.valueOf(steps.get(0).getNodes().get(i).getY()));
            assertEquals(String.valueOf(i),
                    steps.get(0).getNodes().get(i).getLabel());
        }
    }

    @Test
    void lcaDemoSteps() {
        List<Step> steps = lcaService.lca(TREE_EDGES, 7, 3);
        assertEquals(8, steps.size());
        int[] lines = {2, 3, 3, 3, 3, 4, 4, 0};
        for (int i = 0; i < 8; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(3, 2), steps.get(0).getData());
        int[] marks = {7, 4, 1, 0};
        int[] markDepths = {3, 2, 1, 0};
        for (int k = 0; k < 4; k++) {
            assertEquals(List.of(marks[k]),
                    steps.get(1 + k).getHighlight());
            assertEquals(List.of(markDepths[k]),
                    steps.get(1 + k).getData());
        }
        assertEquals(List.of(7, 4, 1, 0), steps.get(4).getSorted());
        assertEquals(List.of(3), steps.get(5).getHighlight());
        assertEquals(List.of(2), steps.get(5).getData());
        assertEquals(List.of(1), steps.get(6).getHighlight());
        assertEquals(List.of(1), steps.get(6).getData());
        assertEquals(List.of(1, 1), steps.get(7).getData());
        assertEquals(List.of(1), steps.get(7).getHighlight());
    }

    @Test
    void lcaEdgeCases() {
        List<Step> root = lcaService.lca(TREE_EDGES, 3, 5);
        assertEquals(8, root.size());
        assertEquals(List.of(0, 0), root.get(7).getData());
        assertEquals(1, lcaService.lca(TREE_EDGES, 9, 3).size());
        assertEquals(1, lcaService.lca(TREE_EDGES, null, 3).size());
        assertEquals(1, lcaService.lca(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0)), 1, 2)
                .size());
    }

    @Test
    void diameterDemoSteps() {
        List<Step> steps = diameterService.diameter(TREE_EDGES);
        assertEquals(18, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        int[] visits1 = {0, 1, 2, 3, 4, 5, 6, 7};
        int[] dists1 = {0, 1, 1, 2, 2, 2, 2, 3};
        for (int k = 0; k < 8; k++) {
            assertEquals(List.of(visits1[k]),
                    steps.get(1 + k).getHighlight());
            assertEquals(List.of(dists1[k]),
                    steps.get(1 + k).getData());
            assertEquals(3, steps.get(1 + k).getLine());
        }
        int[] visits2 = {7, 4, 1, 0, 3, 2, 5, 6};
        int[] dists2 = {0, 1, 2, 3, 3, 4, 5, 5};
        for (int k = 0; k < 8; k++) {
            assertEquals(List.of(visits2[k]),
                    steps.get(9 + k).getHighlight());
            assertEquals(List.of(dists2[k]),
                    steps.get(9 + k).getData());
        }
        assertTrue(steps.get(8).getMessage().contains("7"));
        assertEquals(List.of(7, 4, 1, 0, 2, 5),
                steps.get(17).getData());
        assertEquals(List.of(7, 5), steps.get(17).getHighlight());
        assertEquals(List.of(7, 4, 1, 0, 2, 5),
                steps.get(17).getSorted());
    }

    @Test
    void diameterEdgeCases() {
        List<Step> two = diameterService.diameter(
                List.of(List.of(0, 1)));
        assertEquals(6, two.size());
        assertEquals(List.of(1, 0), two.get(5).getData());
        assertEquals(1, diameterService.diameter(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0))).size());
        assertEquals(1, diameterService.diameter(null).size());
    }

    @Test
    void pathSumDemoSteps() {
        List<Step> steps = pathSumService.pathSum(TREE_EDGES,
                TREE_VALUES, 14);
        assertEquals(10, steps.size());
        assertEquals(List.of(14), steps.get(0).getData());
        assertEquals(TREE_VALUES, nodeValues(steps.get(0)));
        int[] nodes = {0, 1, 3, 4, 7, 2, 5, 6};
        int[] sums = {5, 8, 10, 12, 19, 13, 14, 19};
        for (int k = 0; k < 8; k++) {
            assertEquals(List.of(nodes[k]),
                    steps.get(1 + k).getHighlight());
            assertEquals(List.of(sums[k]),
                    steps.get(1 + k).getData());
            assertEquals(3, steps.get(1 + k).getLine());
        }
        assertEquals(List.of(0, 2, 5), steps.get(7).getSorted());
        assertEquals(List.of(0, 2, 5), steps.get(9).getData());
        assertEquals(List.of(0, 2, 5), steps.get(9).getHighlight());
        assertTrue(steps.get(9).getMessage().contains("Found 1 path"));
    }

    @Test
    void pathSumEdgeCases() {
        List<Step> none = pathSumService.pathSum(TREE_EDGES,
                TREE_VALUES, 100);
        assertEquals(10, none.size());
        assertEquals(List.of(), none.get(9).getData());
        assertTrue(none.get(9).getMessage()
                .contains("No root-to-leaf path"));
        List<Step> ten = pathSumService.pathSum(TREE_EDGES,
                TREE_VALUES, 10);
        assertEquals(List.of(0, 1, 3), ten.get(9).getData());
        assertEquals(1, pathSumService.pathSum(TREE_EDGES,
                List.of(1, 2), 14).size());
        assertEquals(1, pathSumService.pathSum(TREE_EDGES,
                TREE_VALUES, null).size());
    }

    @Test
    void subtreeDemoSteps() {
        List<Step> steps = subtreeQueriesService.subtreeQueries(
                TREE_EDGES, TREE_VALUES);
        assertEquals(10, steps.size());
        assertEquals(List.of(0), steps.get(0).getData());
        int[] order = {3, 7, 4, 1, 5, 6, 2, 0};
        int[] sums = {2, 7, 11, 16, 1, 6, 15, 36};
        for (int k = 0; k < 8; k++) {
            assertEquals(List.of(order[k]),
                    steps.get(1 + k).getHighlight());
            assertEquals(List.of(sums[k]),
                    steps.get(1 + k).getData());
            assertEquals(3, steps.get(1 + k).getLine());
        }
        assertEquals(List.of(3, 7, 4, 1, 5, 6, 2, 0),
                steps.get(8).getSorted());
        assertEquals(List.of(36, 16, 15, 2, 11, 1, 6, 7),
                steps.get(9).getData());
    }

    @Test
    void subtreeEdgeCases() {
        List<Step> two = subtreeQueriesService.subtreeQueries(
                List.of(List.of(0, 1)), List.of(3, 4));
        assertEquals(4, two.size());
        assertEquals(List.of(7, 4), two.get(3).getData());
        assertEquals(1, subtreeQueriesService.subtreeQueries(
                TREE_EDGES, null).size());
        assertEquals(1, subtreeQueriesService.subtreeQueries(
                TREE_EDGES, List.of(1, 2)).size());
    }

    // ---- Controller validators + endpoint count ----

    @Test
    void pushRelabelValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.graphPushRelabel(
                graphRequest(DINIC_EDGES, 0, 5)).getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(List.of(List.of(0, 1, 5)), 0, 1))
                .getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(List.of(List.of(0, 1, 0), List.of(1, 2, 5)),
                        0, 2)).getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(List.of(List.of(0, 1, 100), List.of(1, 2, 5)),
                        0, 2)).getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(DINIC_EDGES, 0, 0)).getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(DINIC_EDGES, 0, 9)).getStatusCode().value());
        assertEquals(400, c.graphPushRelabel(
                graphRequest(DINIC_EDGES, null, 5)).getStatusCode().value());
    }

    @Test
    void arborescenceValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.graphArborescence(
                graphRequest(ARB_EDGES, 0, null)).getStatusCode().value());
        assertEquals(400, c.graphArborescence(new TraceRequest())
                .getStatusCode().value());
        assertEquals(400, c.graphArborescence(
                graphRequest(ARB_EDGES, null, null))
                .getStatusCode().value());
        assertEquals(400, c.graphArborescence(
                graphRequest(List.of(List.of(0, 1, 0)), 0, null))
                .getStatusCode().value());
        assertEquals(400, c.graphArborescence(
                graphRequest(List.of(List.of(0, 1, 5),
                        List.of(2, 3, 5)), 0, null))
                .getStatusCode().value());
        assertEquals(400, c.graphArborescence(
                graphRequest(List.of(List.of(0, 10, 5)), 0, null))
                .getStatusCode().value());
    }

    @Test
    void gomoryHuValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.graphGomoryHu(graphRequest(SW_EDGES))
                .getStatusCode().value());
        assertEquals(400, c.graphGomoryHu(new TraceRequest())
                .getStatusCode().value());
        assertEquals(400, c.graphGomoryHu(
                graphRequest(List.of(List.of(0, 1, 3),
                        List.of(2, 3, 4)))).getStatusCode().value());
        assertEquals(400, c.graphGomoryHu(
                graphRequest(List.of(List.of(0, 1, 0), List.of(1, 2, 5))))
                .getStatusCode().value());
        assertEquals(400, c.graphGomoryHu(
                graphRequest(List.of(List.of(0, 1, 100), List.of(1, 2, 5))))
                .getStatusCode().value());
        assertEquals(400, c.graphGomoryHu(
                graphRequest(List.of(List.of(0, 10, 3), List.of(1, 2, 5))))
                .getStatusCode().value());
    }

    @Test
    void eulerianValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.graphEulerian(graphRequest(EULER_EDGES))
                .getStatusCode().value());
        assertEquals(400, c.graphEulerian(new TraceRequest())
                .getStatusCode().value());
        assertEquals(400, c.graphEulerian(
                graphRequest(List.of(List.of(0, 1), List.of(2, 3))))
                .getStatusCode().value());
        assertEquals(400, c.graphEulerian(
                graphRequest(List.of(List.of(0, 1), List.of(0, 2),
                        List.of(0, 3)))).getStatusCode().value());
        assertEquals(400, c.graphEulerian(
                graphRequest(EULER_EDGES, 9, null))
                .getStatusCode().value());
    }

    @Test
    void matrixValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.matrixIslands(wordRequest(ISLANDS_MATRIX))
                .getStatusCode().value());
        assertEquals(400, c.matrixIslands(wordRequest("1,2;0,1"))
                .getStatusCode().value());
        assertEquals(400, c.matrixIslands(wordRequest("1,2;3"))
                .getStatusCode().value());
        assertEquals(400, c.matrixIslands(new TraceRequest())
                .getStatusCode().value());
        TraceRequest flood = wordRequest(FLOOD_MATRIX);
        flood.setStartCell(List.of(1, 1));
        flood.setValue(2);
        assertEquals(200, c.matrixFloodFill(flood).getStatusCode()
                .value());
        TraceRequest floodOob = wordRequest(FLOOD_MATRIX);
        floodOob.setStartCell(List.of(5, 0));
        floodOob.setValue(2);
        assertEquals(400, c.matrixFloodFill(floodOob).getStatusCode()
                .value());
        TraceRequest floodNoValue = wordRequest(FLOOD_MATRIX);
        floodNoValue.setStartCell(List.of(1, 1));
        assertEquals(400, c.matrixFloodFill(floodNoValue)
                .getStatusCode().value());
        TraceRequest floodNoCell = wordRequest(FLOOD_MATRIX);
        floodNoCell.setValue(2);
        assertEquals(400, c.matrixFloodFill(floodNoCell)
                .getStatusCode().value());
        assertEquals(200, c.matrixMatrix01(wordRequest(MATRIX01_MATRIX))
                .getStatusCode().value());
        assertEquals(400, c.matrixMatrix01(wordRequest("1,1;1,1"))
                .getStatusCode().value());
        assertEquals(400, c.matrixMatrix01(wordRequest("1,2;0,1"))
                .getStatusCode().value());
        assertEquals(200, c.matrixRotting(wordRequest(ROTTING_MATRIX))
                .getStatusCode().value());
        assertEquals(400, c.matrixRotting(wordRequest("2,3;0,1"))
                .getStatusCode().value());
        assertEquals(400, c.matrixRotting(wordRequest("1,2;3"))
                .getStatusCode().value());
    }

    @Test
    void treeValidators() {
        VisualizationController c = controller();
        assertEquals(200, c.treeLca(graphRequest(TREE_EDGES, 7, 3))
                .getStatusCode().value());
        assertEquals(400, c.treeLca(graphRequest(TREE_EDGES, null, 3))
                .getStatusCode().value());
        assertEquals(400, c.treeLca(graphRequest(TREE_EDGES, 9, 3))
                .getStatusCode().value());
        assertEquals(200, c.treeDiameter(graphRequest(TREE_EDGES))
                .getStatusCode().value());
        List<List<Integer>> cycle = List.of(List.of(0, 1),
                List.of(1, 2), List.of(2, 0));
        assertEquals(400, c.treeDiameter(graphRequest(cycle))
                .getStatusCode().value());
        assertEquals(400, c.treeDiameter(new TraceRequest())
                .getStatusCode().value());
        assertEquals(400, c.treeDiameter(graphRequest(List.of(
                List.of(1, 2), List.of(2, 3)))).getStatusCode().value());
        TraceRequest pathSum = graphRequest(TREE_EDGES);
        pathSum.setValues(TREE_VALUES);
        pathSum.setTarget(14);
        assertEquals(200, c.treePathSum(pathSum).getStatusCode()
                .value());
        TraceRequest pathSumBadValues = graphRequest(TREE_EDGES);
        pathSumBadValues.setValues(List.of(1, 2));
        pathSumBadValues.setTarget(14);
        assertEquals(400, c.treePathSum(pathSumBadValues)
                .getStatusCode().value());
        TraceRequest pathSumNoTarget = graphRequest(TREE_EDGES);
        pathSumNoTarget.setValues(TREE_VALUES);
        assertEquals(400, c.treePathSum(pathSumNoTarget)
                .getStatusCode().value());
        TraceRequest subtree = graphRequest(TREE_EDGES);
        subtree.setValues(TREE_VALUES);
        assertEquals(200, c.treeSubtreeQueries(subtree).getStatusCode()
                .value());
        assertEquals(400, c.treeSubtreeQueries(graphRequest(TREE_EDGES))
                .getStatusCode().value());
        TraceRequest subtreeBadValues = graphRequest(TREE_EDGES);
        subtreeBadValues.setValues(List.of(1, 2, 3));
        assertEquals(400, c.treeSubtreeQueries(subtreeBadValues)
                .getStatusCode().value());
    }

    @Test
    void endpoints() {
        Set<String> ctrl = new TreeSet<>();
        for (Method m : VisualizationController.class.getDeclaredMethods()) {
            PostMapping pm = m.getAnnotation(PostMapping.class);
            if (pm != null) {
                ctrl.add("/api" + pm.value());
            }
        }
        List<String> home = (List<String>) new HomeController().home()
                .get("endpoints");
        Set<String> homeSet = new TreeSet<>();
        for (String e : home) {
            homeSet.add(e.substring("POST ".length()));
        }
        assertEquals(146, ctrl.size());
        assertEquals(146, homeSet.size());
        assertEquals(ctrl, homeSet);
        for (String p : List.of("/api/graph/pushrelabel",
                "/api/graph/arborescence", "/api/graph/gomoryhu",
                "/api/graph/eulerian", "/api/matrix/islands",
                "/api/matrix/floodfill", "/api/matrix/matrix01",
                "/api/matrix/rotting", "/api/tree/lca",
                "/api/tree/diameter", "/api/tree/pathsum",
                "/api/tree/subtreequeries")) {
            assertTrue(ctrl.contains(p));
        }
    }
}
