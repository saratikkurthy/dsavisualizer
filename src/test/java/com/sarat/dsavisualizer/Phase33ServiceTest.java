package com.sarat.dsavisualizer;

import com.sarat.dsavisualizer.controller.HomeController;
import com.sarat.dsavisualizer.controller.VisualizationController;
import com.sarat.dsavisualizer.model.Step;
import com.sarat.dsavisualizer.model.TraceRequest;
import com.sarat.dsavisualizer.service.BlossomService;
import com.sarat.dsavisualizer.service.BurstBalloonsService;
import com.sarat.dsavisualizer.service.DecodeWaysService;
import com.sarat.dsavisualizer.service.EggDropService;
import com.sarat.dsavisualizer.service.GameOfLifeService;
import com.sarat.dsavisualizer.service.GraphColoringService;
import com.sarat.dsavisualizer.service.KthSmallestService;
import com.sarat.dsavisualizer.service.MaxCliqueService;
import com.sarat.dsavisualizer.service.RowMedianService;
import com.sarat.dsavisualizer.service.Search2d2Service;
import com.sarat.dsavisualizer.service.VertexCoverService;
import com.sarat.dsavisualizer.service.WordBreakService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Phase 33 service tests. Blossom checks the demo (6
 * steps: build + augment [0] + contract {0,1,2} +
 * augment [1,3] + augment [1,3,5] + final, size 3).
 * Max clique checks the demo (22 steps, the 20 pinned
 * (R,P,X) calls, clique [0,1,2,3]). Graph coloring
 * checks the demo (8 steps, order [1,3,0,2,4,5],
 * colors [2,1,3,2,1,3]). Vertex cover checks the demo
 * (6 steps, cover [0,1,2,3]). Game of Life (18 steps,
 * blinker turns horizontal), Search 2D II (6 steps,
 * staircase path (0,3),(0,2),(1,2),(2,2)), Kth
 * Smallest (6 steps, 13, 4 iterations) and Row Median
 * (5 steps, 5, 3 iterations) check their demos. Egg
 * Drop (5 steps, 3 moves, dp rows [0,1,1]/[0,2,3]/
 * [0,3,6]), Burst Balloons (12 steps, 167, 10 cells),
 * Word Break (12 steps, true, dp row) and Decode Ways
 * (6 steps, 5, dp [1,1,2,3,5]) check their demos. The
 * 400 tests call the controller endpoints directly —
 * the controller is built with nulls for the other
 * services because the validators 400 before any
 * service is touched (the Phase 16 precedent).
 */
class Phase33ServiceTest {

    private final BlossomService blossomService = new BlossomService();
    private final MaxCliqueService maxCliqueService =
            new MaxCliqueService();
    private final GraphColoringService graphColoringService =
            new GraphColoringService();
    private final VertexCoverService vertexCoverService =
            new VertexCoverService();
    private final GameOfLifeService gameOfLifeService =
            new GameOfLifeService();
    private final Search2d2Service search2d2Service =
            new Search2d2Service();
    private final KthSmallestService kthSmallestService =
            new KthSmallestService();
    private final RowMedianService rowMedianService =
            new RowMedianService();
    private final EggDropService eggDropService = new EggDropService();
    private final BurstBalloonsService burstBalloonsService =
            new BurstBalloonsService();
    private final WordBreakService wordBreakService =
            new WordBreakService();
    private final DecodeWaysService decodeWaysService =
            new DecodeWaysService();

    static final List<List<Integer>> BLOSSOM_EDGES = List.of(
            List.of(0, 1), List.of(1, 2), List.of(2, 0),
            List.of(0, 3), List.of(3, 4), List.of(4, 5));
    static final List<List<Integer>> CLIQUE_EDGES = List.of(
            List.of(0, 1), List.of(0, 2), List.of(0, 3),
            List.of(1, 2), List.of(1, 3), List.of(2, 3),
            List.of(3, 4), List.of(4, 5));
    static final List<List<Integer>> COLOR_EDGES = List.of(
            List.of(0, 1), List.of(1, 2), List.of(2, 0),
            List.of(3, 4), List.of(4, 5), List.of(5, 3),
            List.of(1, 3));
    static final List<List<Integer>> COVER_EDGES = List.of(
            List.of(0, 1), List.of(1, 2), List.of(2, 3),
            List.of(3, 4));
    static final String LIFE_MATRIX = "0,1,0,0;0,1,0,0;0,1,0,0;0,0,0,0";
    static final String SEARCH_MATRIX =
            "1,4,7,11;2,5,8,12;3,6,9,16;10,13,14,17";
    static final String KTH_MATRIX = "1,5,9;10,11,13;12,13,15";
    static final String MEDIAN_MATRIX = "1,3,5;2,6,9;3,6,9";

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
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null,
                null,
                new BlossomService(), new MaxCliqueService(),
                new GraphColoringService(), new VertexCoverService(),
                new GameOfLifeService(), new Search2d2Service(),
                new KthSmallestService(), new RowMedianService(),
                new EggDropService(), new BurstBalloonsService(),
                new WordBreakService(), new DecodeWaysService());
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

    static TraceRequest wordTargetRequest(String word, Integer target) {
        TraceRequest request = new TraceRequest();
        request.setWord(word);
        request.setTarget(target);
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

    // ---- Blossom ----

    @Test
    void blossomDemoSteps() {
        List<Step> steps = blossomService.blossom(BLOSSOM_EDGES);
        assertEquals(6, steps.size());
        int[] lines = {2, 3, 4, 3, 3, 0};
        for (int i = 0; i < 6; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(0), steps.get(1).getData());
        assertEquals(List.of(0), steps.get(1).getHighlight());
        assertEquals(List.of(0), steps.get(2).getData());
        assertEquals(List.of(0, 1, 2), steps.get(2).getHighlight());
        assertEquals(List.of(1, 3), steps.get(3).getData());
        assertEquals(List.of(2), steps.get(3).getHighlight());
        assertEquals(List.of(1, 3, 5), steps.get(4).getData());
        assertEquals(List.of(4), steps.get(4).getHighlight());
        assertEquals(List.of(1, 3, 5), steps.get(5).getData());
        assertTrue(steps.get(5).getMessage().contains("3"));
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(6, steps.get(0).getEdges().size());
        assertNull(steps.get(0).getEdges().get(0).getWeight());
    }

    @Test
    void blossomEdgeCases() {
        List<Step> single = blossomService.blossom(
                List.of(List.of(0, 1)));
        assertEquals(3, single.size());
        assertEquals(List.of(0), single.get(2).getData());
        List<Step> triangle = blossomService.blossom(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0)));
        assertEquals(4, triangle.size());
        assertEquals(List.of(0, 1, 2), triangle.get(2).getHighlight());
        assertEquals(List.of(0), triangle.get(3).getData());
        assertEquals(1, blossomService.blossom(null).size());
        assertEquals(1, blossomService.blossom(List.of()).size());
    }

    // ---- Max clique ----

    @Test
    void maxCliqueDemoSteps() {
        List<Step> steps = maxCliqueService.maxClique(CLIQUE_EDGES);
        assertEquals(22, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(0, 1, 2, 3, 4, 5), steps.get(0).getAux());
        assertEquals(List.of(), steps.get(0).getHighlight());
        int[][][] calls = {
                {{}, {0, 1, 2, 3, 4, 5}, {}},
                {{0}, {1, 2, 3}, {}},
                {{0, 1}, {2, 3}, {}},
                {{0, 1, 2}, {3}, {}},
                {{0, 1, 2, 3}, {}, {}},
                {{0, 1, 3}, {}, {2}},
                {{0, 2}, {3}, {1}},
                {{0, 2, 3}, {}, {1}},
                {{0, 3}, {}, {1, 2}},
                {{1}, {2, 3}, {0}},
                {{1, 2}, {3}, {0}},
                {{1, 2, 3}, {}, {0}},
                {{1, 3}, {}, {0, 2}},
                {{2}, {3}, {0, 1}},
                {{2, 3}, {}, {0, 1}},
                {{3}, {4}, {0, 1, 2}},
                {{3, 4}, {}, {}},
                {{4}, {5}, {3}},
                {{4, 5}, {}, {}},
                {{5}, {}, {4}},
        };
        for (int k = 0; k < 20; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(calls[k][0]), steps.get(1 + k).getData());
            assertEquals(ints(calls[k][1]), steps.get(1 + k).getAux());
            assertEquals(ints(calls[k][2]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(21).getLine());
        assertEquals(List.of(0, 1, 2, 3), steps.get(21).getData());
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(8, steps.get(0).getEdges().size());
    }

    @Test
    void maxCliqueEdgeCases() {
        List<Step> single = maxCliqueService.maxClique(
                List.of(List.of(0, 1)));
        assertEquals(6, single.size());
        assertEquals(List.of(0, 1), single.get(5).getData());
        assertEquals(1, maxCliqueService.maxClique(null).size());
    }

    // ---- Graph coloring ----

    @Test
    void graphColoringDemoSteps() {
        List<Step> steps = graphColoringService.graphColoring(
                COLOR_EDGES);
        assertEquals(8, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(0, 0, 0, 0, 0, 0), steps.get(0).getData());
        assertEquals(List.of(1, 3, 0, 2, 4, 5), steps.get(0).getAux());
        int[] order = {1, 3, 0, 2, 4, 5};
        int[][] colors = {
                {0, 1, 0, 0, 0, 0}, {0, 1, 0, 2, 0, 0},
                {2, 1, 0, 2, 0, 0}, {2, 1, 3, 2, 0, 0},
                {2, 1, 3, 2, 1, 0}, {2, 1, 3, 2, 1, 3}};
        for (int k = 0; k < 6; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(colors[k]), steps.get(1 + k).getData());
            assertEquals(List.of(order[k]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(7).getLine());
        assertEquals(List.of(2, 1, 3, 2, 1, 3), steps.get(7).getData());
        assertTrue(steps.get(7).getMessage().contains("3"));
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(7, steps.get(0).getEdges().size());
    }

    @Test
    void graphColoringEdgeCases() {
        List<Step> single = graphColoringService.graphColoring(
                List.of(List.of(0, 1)));
        assertEquals(4, single.size());
        assertEquals(List.of(1, 2), single.get(3).getData());
        assertEquals(1, graphColoringService.graphColoring(null).size());
    }

    // ---- Vertex cover ----

    @Test
    void vertexCoverDemoSteps() {
        List<Step> steps = vertexCoverService.vertexCover(COVER_EDGES);
        assertEquals(6, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        int[][] covers = {{0, 1}, {0, 1}, {0, 1, 2, 3}, {0, 1, 2, 3}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 4}};
        for (int k = 0; k < 4; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(covers[k]), steps.get(1 + k).getData());
            assertEquals(ints(edges[k]), steps.get(1 + k).getHighlight());
        }
        assertTrue(steps.get(1).getMessage().contains("pick"));
        assertTrue(steps.get(2).getMessage().contains("already"));
        assertEquals(0, steps.get(5).getLine());
        assertEquals(List.of(0, 1, 2, 3), steps.get(5).getData());
        assertEquals(5, steps.get(0).getNodes().size());
        assertEquals(4, steps.get(0).getEdges().size());
    }

    @Test
    void vertexCoverEdgeCases() {
        List<Step> triangle = vertexCoverService.vertexCover(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0)));
        assertEquals(5, triangle.size());
        assertEquals(List.of(0, 1), triangle.get(4).getData());
        assertEquals(1, vertexCoverService.vertexCover(null).size());
    }

    // ---- Game of Life ----

    @Test
    void gameOfLifeDemoSteps() {
        List<Step> steps = gameOfLifeService.gameOfLife(LIFE_MATRIX);
        assertEquals(18, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(3), steps.get(0).getData());
        assertEquals(16, steps.get(0).getNodes().size());
        int[][] cells = {
                {0, 0, 2, 0}, {0, 1, 1, 0}, {0, 2, 2, 0}, {0, 3, 0, 0},
                {1, 0, 3, 1}, {1, 1, 2, 1}, {1, 2, 3, 1}, {1, 3, 0, 0},
                {2, 0, 2, 0}, {2, 1, 1, 0}, {2, 2, 2, 0}, {2, 3, 0, 0},
                {3, 0, 1, 0}, {3, 1, 1, 0}, {3, 2, 1, 0}, {3, 3, 0, 0}};
        for (int k = 0; k < 16; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cells[k]), steps.get(1 + k).getData());
            assertEquals(List.of(k), steps.get(1 + k).getHighlight());
        }
        // During cell steps the nodes show the CURRENT generation.
        assertEquals(List.of(0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0,
                0, 0, 0, 0), nodeValues(steps.get(1)));
        assertEquals(0, steps.get(17).getLine());
        assertEquals(List.of(3), steps.get(17).getData());
        assertEquals(List.of(0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0,
                0, 0, 0, 0), nodeValues(steps.get(17)));
    }

    @Test
    void gameOfLifeEdgeCases() {
        List<Step> dead = gameOfLifeService.gameOfLife("0,0;0,0");
        assertEquals(6, dead.size());
        assertEquals(List.of(0), dead.get(5).getData());
        assertEquals(1, gameOfLifeService.gameOfLife("1,2;0,1").size());
        assertEquals(1, gameOfLifeService.gameOfLife(null).size());
    }

    // ---- Search 2D II ----

    @Test
    void search2d2DemoSteps() {
        List<Step> steps = search2d2Service.search2d2(SEARCH_MATRIX, 9);
        assertEquals(6, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(0, 3), steps.get(0).getData());
        int[][] checks = {{0, 3, 11}, {0, 2, 7}, {1, 2, 8}, {2, 2, 9}};
        int[] cells = {3, 2, 6, 10};
        for (int k = 0; k < 4; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(checks[k]), steps.get(1 + k).getData());
            assertEquals(List.of(cells[k]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(5).getLine());
        assertEquals(List.of(2, 2), steps.get(5).getData());
        assertEquals(16, steps.get(0).getNodes().size());
    }

    @Test
    void search2d2EdgeCases() {
        List<Step> absent = search2d2Service.search2d2(SEARCH_MATRIX, 20);
        assertEquals(6, absent.size());
        assertEquals(List.of(-1, -1), absent.get(5).getData());
        assertEquals(List.of(3, 3, 17), absent.get(4).getData());
        assertEquals(1, search2d2Service.search2d2(SEARCH_MATRIX,
                null).size());
        assertEquals(1, search2d2Service.search2d2(null, 9).size());
    }

    // ---- Kth smallest ----

    @Test
    void kthSmallestDemoSteps() {
        List<Step> steps = kthSmallestService.kthSmallest(KTH_MATRIX, 8);
        assertEquals(6, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(1, 15), steps.get(0).getData());
        int[][] iters = {{1, 15, 8, 2}, {9, 15, 12, 6},
                {13, 15, 14, 8}, {13, 14, 13, 8}};
        for (int k = 0; k < 4; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(iters[k]), steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(5).getLine());
        assertEquals(List.of(13), steps.get(5).getData());
        assertEquals(9, steps.get(0).getNodes().size());
    }

    @Test
    void kthSmallestEdgeCases() {
        List<Step> first = kthSmallestService.kthSmallest(KTH_MATRIX, 1);
        assertEquals(List.of(1), first.get(first.size() - 1).getData());
        List<Step> last = kthSmallestService.kthSmallest(KTH_MATRIX, 9);
        assertEquals(List.of(15), last.get(last.size() - 1).getData());
        assertEquals(1, kthSmallestService.kthSmallest(KTH_MATRIX,
                0).size());
        assertEquals(1, kthSmallestService.kthSmallest(KTH_MATRIX,
                10).size());
        assertEquals(1, kthSmallestService.kthSmallest(KTH_MATRIX,
                null).size());
        assertEquals(1, kthSmallestService.kthSmallest(null, 8).size());
    }

    // ---- Row median ----

    @Test
    void rowMedianDemoSteps() {
        List<Step> steps = rowMedianService.rowMedian(MEDIAN_MATRIX);
        assertEquals(5, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(1, 9), steps.get(0).getData());
        int[][] iters = {{1, 9, 5, 5}, {1, 5, 3, 4}, {4, 5, 4, 4}};
        for (int k = 0; k < 3; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(iters[k]), steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(4).getLine());
        assertEquals(List.of(5), steps.get(4).getData());
        assertEquals(9, steps.get(0).getNodes().size());
    }

    @Test
    void rowMedianEdgeCases() {
        List<Step> seq = rowMedianService.rowMedian(
                "1,2,3;4,5,6;7,8,9");
        assertEquals(List.of(5), seq.get(seq.size() - 1).getData());
        assertEquals(1, rowMedianService.rowMedian(null).size());
        assertEquals(1, rowMedianService.rowMedian("1,2;3").size());
    }

    // ---- Egg drop ----

    @Test
    void eggDropDemoSteps() {
        List<Step> steps = eggDropService.eggDrop(2, 6);
        assertEquals(5, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(List.of(0, 0, 0)), steps.get(0).getTable());
        assertEquals(List.of(0, 0), steps.get(0).getData());
        int[][] rows = {{1, 1}, {2, 3}, {3, 6}};
        for (int k = 0; k < 3; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(rows[k]), steps.get(1 + k).getData());
        }
        assertEquals(List.of(List.of(0, 0, 0), List.of(0, 1, 1),
                List.of(0, 2, 3), List.of(0, 3, 6)),
                steps.get(4).getTable());
        assertEquals(0, steps.get(4).getLine());
        assertEquals(List.of(3), steps.get(4).getData());
        assertNull(steps.get(0).getNodes());
    }

    @Test
    void eggDropEdgeCases() {
        List<Step> one = eggDropService.eggDrop(1, 1);
        assertEquals(3, one.size());
        assertEquals(List.of(1), one.get(2).getData());
        List<Step> linear = eggDropService.eggDrop(1, 5);
        assertEquals(7, linear.size());
        assertEquals(List.of(5), linear.get(6).getData());
        assertEquals(1, eggDropService.eggDrop(null, 6).size());
        assertEquals(1, eggDropService.eggDrop(2, null).size());
        assertEquals(1, eggDropService.eggDrop(0, 6).size());
    }

    // ---- Burst balloons ----

    @Test
    void burstBalloonsDemoSteps() {
        List<Step> steps = burstBalloonsService.burstBalloons(
                List.of(3, 1, 5, 8));
        assertEquals(12, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(6, steps.get(0).getTable().size());
        assertEquals(List.of(0, 0, 0, 0, 0, 0),
                steps.get(0).getTable().get(0));
        int[][] cells = {
                {0, 2, 1, 3}, {1, 3, 2, 15}, {2, 4, 3, 40},
                {3, 5, 4, 40}, {0, 3, 1, 30}, {1, 4, 3, 135},
                {2, 5, 4, 48}, {0, 4, 1, 159}, {1, 5, 4, 159},
                {0, 5, 4, 167}};
        for (int k = 0; k < 10; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cells[k]), steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(11).getLine());
        assertEquals(List.of(167), steps.get(11).getData());
        assertEquals(167, steps.get(11).getTable().get(0).get(5));
        assertNull(steps.get(0).getNodes());
    }

    @Test
    void burstBalloonsEdgeCases() {
        List<Step> two = burstBalloonsService.burstBalloons(
                List.of(1, 2));
        assertEquals(5, two.size());
        assertEquals(List.of(4), two.get(4).getData());
        assertEquals(1, burstBalloonsService.burstBalloons(null).size());
        assertEquals(1, burstBalloonsService.burstBalloons(
                List.of()).size());
    }

    // ---- Word break ----

    @Test
    void wordBreakDemoSteps() {
        List<Step> steps = wordBreakService.wordBreak("catsanddog",
                List.of("cat", "cats", "and", "sand", "dog"));
        assertEquals(12, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(List.of(1)), steps.get(0).getTable());
        assertEquals(List.of(0, 1, -1), steps.get(0).getData());
        int[][] positions = {
                {1, 0, -1}, {2, 0, -1}, {3, 1, 0}, {4, 1, 0},
                {5, 0, -1}, {6, 0, -1}, {7, 1, 3}, {8, 0, -1},
                {9, 0, -1}, {10, 1, 7}};
        for (int k = 0; k < 10; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(positions[k]),
                    steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(11).getLine());
        assertEquals(List.of(1), steps.get(11).getData());
        assertEquals(List.of(List.of(1, 0, 0, 1, 1, 0, 0, 1, 0, 0, 1)),
                steps.get(11).getTable());
        assertNull(steps.get(0).getNodes());
    }

    @Test
    void wordBreakEdgeCases() {
        List<Step> yes = wordBreakService.wordBreak("a", List.of("a"));
        assertEquals(3, yes.size());
        assertEquals(List.of(1), yes.get(2).getData());
        List<Step> no = wordBreakService.wordBreak("b", List.of("a"));
        assertEquals(List.of(0), no.get(no.size() - 1).getData());
        assertEquals(1, wordBreakService.wordBreak(null,
                List.of("a")).size());
        assertEquals(1, wordBreakService.wordBreak("a", null).size());
    }

    // ---- Decode ways ----

    @Test
    void decodeWaysDemoSteps() {
        List<Step> steps = decodeWaysService.decodeWays("1226");
        assertEquals(6, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(List.of(1)), steps.get(0).getTable());
        assertEquals(List.of(0, 0, 0, 1), steps.get(0).getData());
        int[][] positions = {
                {1, 1, 0, 1}, {2, 1, 1, 2}, {3, 2, 1, 3}, {4, 3, 2, 5}};
        for (int k = 0; k < 4; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(positions[k]),
                    steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(5).getLine());
        assertEquals(List.of(5), steps.get(5).getData());
        assertEquals(List.of(List.of(1, 1, 2, 3, 5)),
                steps.get(5).getTable());
        assertNull(steps.get(0).getNodes());
    }

    @Test
    void decodeWaysEdgeCases() {
        List<Step> zero = decodeWaysService.decodeWays("0");
        assertEquals(3, zero.size());
        assertEquals(List.of(0), zero.get(2).getData());
        List<Step> two26 = decodeWaysService.decodeWays("226");
        assertEquals(List.of(3), two26.get(two26.size() - 1).getData());
        assertEquals(1, decodeWaysService.decodeWays("12a").size());
        assertEquals(1, decodeWaysService.decodeWays(null).size());
    }

    // ---- Controller validators ----

    private void assertStatus(int expected, ResponseEntity<?> response) {
        assertEquals(expected, response.getStatusCode().value());
    }

    @Test
    void blossomController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphBlossom(graphRequest(BLOSSOM_EDGES)));
        assertStatus(400, c.graphBlossom(new TraceRequest()));
        assertStatus(400, c.graphBlossom(graphRequest(
                List.of(List.of(0, 0)))));
        assertStatus(400, c.graphBlossom(graphRequest(
                List.of(List.of(0, 10)))));
        List<List<Integer>> thirteen = new ArrayList<>();
        for (int i = 0; i < 13; i++) {
            thirteen.add(List.of(i % 10, (i + 1) % 10));
        }
        assertStatus(400, c.graphBlossom(graphRequest(thirteen)));
    }

    @Test
    void maxCliqueController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphMaxClique(graphRequest(CLIQUE_EDGES)));
        assertStatus(400, c.graphMaxClique(new TraceRequest()));
        assertStatus(400, c.graphMaxClique(graphRequest(
                List.of(List.of(0, 8)))));
        assertStatus(400, c.graphMaxClique(graphRequest(
                List.of(List.of(1, 1)))));
    }

    @Test
    void graphColoringController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphGraphColoring(
                graphRequest(COLOR_EDGES)));
        assertStatus(400, c.graphGraphColoring(new TraceRequest()));
        assertStatus(400, c.graphGraphColoring(graphRequest(
                List.of(List.of(0, 10)))));
        assertStatus(400, c.graphGraphColoring(graphRequest(
                List.of(List.of(2, 2)))));
    }

    @Test
    void vertexCoverController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphVertexCover(
                graphRequest(COVER_EDGES)));
        assertStatus(400, c.graphVertexCover(new TraceRequest()));
        assertStatus(400, c.graphVertexCover(graphRequest(
                List.of(List.of(0, 10)))));
        assertStatus(400, c.graphVertexCover(graphRequest(
                List.of(List.of(3, 3)))));
    }

    @Test
    void gameOfLifeController() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixGameOfLife(wordRequest(LIFE_MATRIX)));
        assertStatus(400, c.matrixGameOfLife(wordRequest("1,2;0,1")));
        assertStatus(400, c.matrixGameOfLife(wordRequest("1,2;3")));
        assertStatus(400, c.matrixGameOfLife(new TraceRequest()));
    }

    @Test
    void search2d2Controller() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixSearch2d2(
                wordTargetRequest(SEARCH_MATRIX, 9)));
        assertStatus(400, c.matrixSearch2d2(
                wordTargetRequest("1,4;3,2", 3)));
        assertStatus(400, c.matrixSearch2d2(
                wordTargetRequest("2,1;3,4", 3)));
        assertStatus(400, c.matrixSearch2d2(
                wordTargetRequest(SEARCH_MATRIX, null)));
        assertStatus(400, c.matrixSearch2d2(new TraceRequest()));
    }

    @Test
    void kthSmallestController() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixKthSmallest(
                wordTargetRequest(KTH_MATRIX, 8)));
        assertStatus(400, c.matrixKthSmallest(
                wordTargetRequest(KTH_MATRIX, 0)));
        assertStatus(400, c.matrixKthSmallest(
                wordTargetRequest(KTH_MATRIX, 10)));
        assertStatus(400, c.matrixKthSmallest(
                wordTargetRequest(KTH_MATRIX, null)));
        assertStatus(400, c.matrixKthSmallest(
                wordTargetRequest("9,5;1,2", 2)));
    }

    @Test
    void rowMedianController() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixRowMedian(wordRequest(MEDIAN_MATRIX)));
        assertStatus(400, c.matrixRowMedian(wordRequest("1,2;3,4")));
        assertStatus(400, c.matrixRowMedian(
                wordRequest("3,1,5;2,6,9;3,6,9")));
        assertStatus(400, c.matrixRowMedian(new TraceRequest()));
    }

    @Test
    void eggDropController() {
        VisualizationController c = controller();
        TraceRequest ok = new TraceRequest();
        ok.setValue(2);
        ok.setTarget(6);
        assertStatus(200, c.eggDrop(ok));
        TraceRequest noEggs = new TraceRequest();
        noEggs.setTarget(6);
        assertStatus(400, c.eggDrop(noEggs));
        TraceRequest eggs0 = new TraceRequest();
        eggs0.setValue(0);
        eggs0.setTarget(6);
        assertStatus(400, c.eggDrop(eggs0));
        TraceRequest eggs6 = new TraceRequest();
        eggs6.setValue(6);
        eggs6.setTarget(6);
        assertStatus(400, c.eggDrop(eggs6));
        TraceRequest floors31 = new TraceRequest();
        floors31.setValue(2);
        floors31.setTarget(31);
        assertStatus(400, c.eggDrop(floors31));
        TraceRequest noFloors = new TraceRequest();
        noFloors.setValue(2);
        assertStatus(400, c.eggDrop(noFloors));
    }

    @Test
    void burstBalloonsController() {
        VisualizationController c = controller();
        TraceRequest ok = new TraceRequest();
        ok.setValues(List.of(3, 1, 5, 8));
        assertStatus(200, c.burstBalloons(ok));
        assertStatus(400, c.burstBalloons(new TraceRequest()));
        TraceRequest one = new TraceRequest();
        one.setValues(List.of(5));
        assertStatus(400, c.burstBalloons(one));
        TraceRequest seven = new TraceRequest();
        seven.setValues(List.of(1, 2, 3, 4, 5, 6, 7));
        assertStatus(400, c.burstBalloons(seven));
        TraceRequest zero = new TraceRequest();
        zero.setValues(List.of(0, 5));
        assertStatus(400, c.burstBalloons(zero));
        TraceRequest hundred = new TraceRequest();
        hundred.setValues(List.of(100, 5));
        assertStatus(400, c.burstBalloons(hundred));
    }

    @Test
    void wordBreakController() {
        VisualizationController c = controller();
        TraceRequest ok = wordRequest("catsanddog");
        ok.setWords(List.of("cat", "cats", "and", "sand", "dog"));
        assertStatus(200, c.wordBreak(ok));
        assertStatus(400, c.wordBreak(new TraceRequest()));
        TraceRequest upper = wordRequest("Cats");
        upper.setWords(List.of("cat"));
        assertStatus(400, c.wordBreak(upper));
        TraceRequest longWord = wordRequest("abcdefghijklmnop");
        longWord.setWords(List.of("a"));
        assertStatus(400, c.wordBreak(longWord));
        TraceRequest noDict = wordRequest("cat");
        assertStatus(400, c.wordBreak(noDict));
        TraceRequest badDict = wordRequest("cat");
        badDict.setWords(List.of("Cat"));
        assertStatus(400, c.wordBreak(badDict));
        TraceRequest eleven = wordRequest("cat");
        eleven.setWords(List.of("a", "b", "c", "d", "e", "f", "g",
                "h", "i", "j", "k"));
        assertStatus(400, c.wordBreak(eleven));
    }

    @Test
    void decodeWaysController() {
        VisualizationController c = controller();
        assertStatus(200, c.decodeWays(wordRequest("1226")));
        assertStatus(400, c.decodeWays(wordRequest("12a")));
        assertStatus(400, c.decodeWays(wordRequest("")));
        assertStatus(400, c.decodeWays(wordRequest("1234567890123456")));
        assertStatus(400, c.decodeWays(new TraceRequest()));
    }

    // ---- Endpoints 158 vs 158 (reflection) ----

    @Test
    void endpointsMatchHome() {
        Set<String> ctrl = new TreeSet<>();
        for (Method m : VisualizationController.class.getDeclaredMethods()) {
            PostMapping pm = m.getAnnotation(PostMapping.class);
            if (pm != null) {
                ctrl.add("/api" + pm.value());
            }
        }
        @SuppressWarnings("unchecked")
        List<String> home = (List<String>) new HomeController().home()
                .get("endpoints");
        Set<String> homeSet = new TreeSet<>();
        for (String e : home) {
            homeSet.add(e.substring("POST ".length()));
        }
        assertEquals(158, ctrl.size());
        assertEquals(158, homeSet.size());
        assertEquals(ctrl, homeSet);
        for (String p : List.of("/api/graph/blossom",
                "/api/graph/maxclique", "/api/graph/graphcoloring",
                "/api/graph/vertexcover", "/api/matrix/gameoflife",
                "/api/matrix/search2d2", "/api/matrix/kthsmallest",
                "/api/matrix/rowmedian", "/api/dp/eggdrop",
                "/api/dp/burstballoons", "/api/dp/wordbreak",
                "/api/dp/decodeways")) {
            assertTrue(ctrl.contains(p), p);
        }
    }
}
