package com.sarat.dsavisualizer;

import com.sarat.dsavisualizer.controller.HomeController;
import com.sarat.dsavisualizer.controller.VisualizationController;
import com.sarat.dsavisualizer.model.Step;
import com.sarat.dsavisualizer.model.TraceRequest;
import com.sarat.dsavisualizer.service.DistinctSubseqService;
import com.sarat.dsavisualizer.service.DominatingSetService;
import com.sarat.dsavisualizer.service.HamiltonianService;
import com.sarat.dsavisualizer.service.MatExpService;
import com.sarat.dsavisualizer.service.MisService;
import com.sarat.dsavisualizer.service.PalPartitionService;
import com.sarat.dsavisualizer.service.RegexMatchService;
import com.sarat.dsavisualizer.service.ReshapeService;
import com.sarat.dsavisualizer.service.SpiralGenService;
import com.sarat.dsavisualizer.service.ToeplitzService;
import com.sarat.dsavisualizer.service.TwoSatService;
import com.sarat.dsavisualizer.service.WildcardMatchService;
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
 * Phase 34 service tests. 2-SAT checks the demo (8
 * steps: build + 4 clauses + 2 SCCs + final, assignment
 * [0,1,0]) and the unsat instance (final data []).
 * Hamiltonian checks the demo (13 steps, the 11 pinned
 * events, cycle [0,1,4,3,2,0]) and a no-cycle path.
 * MIS checks the demo (8 steps, post-order
 * [3,4,1,5,2,0], chosen [0,3,4,5]). Dominating set
 * checks the demo (5 steps, picks [1,4,5]). Regex
 * matching (17 steps, true), wildcard matching (22
 * steps, true), palindrome partitioning (9 steps, 2
 * partitions) and distinct subsequences (23 steps, 5)
 * check their demos and tables. Matrix exponentiation
 * (6 steps, M^10 = [[89,55],[55,34]]), spiral
 * generation (18 steps), reshape (8 steps) and
 * Toeplitz (6 steps, true; false instance [[1,2],
 * [2,2]]) check their demos. The 400 tests call the
 * controller endpoints directly \u2014 the controller is
 * built with nulls for the other services because the
 * validators 400 before any service is touched (the
 * Phase 16 precedent).
 */
class Phase34ServiceTest {

    private final TwoSatService twoSatService = new TwoSatService();
    private final HamiltonianService hamiltonianService =
            new HamiltonianService();
    private final MisService misService = new MisService();
    private final DominatingSetService dominatingSetService =
            new DominatingSetService();
    private final RegexMatchService regexMatchService =
            new RegexMatchService();
    private final WildcardMatchService wildcardMatchService =
            new WildcardMatchService();
    private final PalPartitionService palPartitionService =
            new PalPartitionService();
    private final DistinctSubseqService distinctSubseqService =
            new DistinctSubseqService();
    private final MatExpService matExpService = new MatExpService();
    private final SpiralGenService spiralGenService =
            new SpiralGenService();
    private final ReshapeService reshapeService = new ReshapeService();
    private final ToeplitzService toeplitzService =
            new ToeplitzService();

    static final String TWOSAT_CLAUSES = "1,2;-1,3;-2,-3;2,3";
    static final List<List<Integer>> HAMILTONIAN_EDGES = List.of(
            List.of(0, 1), List.of(0, 2), List.of(1, 3),
            List.of(2, 3), List.of(3, 4), List.of(1, 4));
    static final List<List<Integer>> MIS_EDGES = List.of(
            List.of(0, 1), List.of(0, 2), List.of(1, 3),
            List.of(1, 4), List.of(2, 5));
    static final List<List<Integer>> DOMINATING_EDGES = List.of(
            List.of(0, 1), List.of(1, 2), List.of(2, 3),
            List.of(3, 4), List.of(4, 5), List.of(5, 6));
    static final String RESHAPE_MATRIX = "1,2;3,4;5,6";
    static final String TOEPLITZ_MATRIX = "1,2,3;4,1,2;5,4,1";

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
                null, null, null, null, null, null, null, null,
                null, null, null, null, null,
                new TwoSatService(), new HamiltonianService(),
                new MisService(), new DominatingSetService(),
                new RegexMatchService(), new WildcardMatchService(),
                new PalPartitionService(), new DistinctSubseqService(),
                new MatExpService(), new SpiralGenService(),
                new ReshapeService(), new ToeplitzService());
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

    static TraceRequest wordWordsRequest(String word,
                                         List<String> words) {
        TraceRequest request = new TraceRequest();
        request.setWord(word);
        request.setWords(words);
        return request;
    }

    static TraceRequest wordValueRequest(String word, Integer value) {
        TraceRequest request = new TraceRequest();
        request.setWord(word);
        request.setValue(value);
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

    static List<Integer> edgePairs(Step step) {
        List<Integer> pairs = new ArrayList<>();
        for (int i = 0; i < step.getEdges().size(); i++) {
            pairs.add(step.getEdges().get(i).getFrom());
            pairs.add(step.getEdges().get(i).getTo());
        }
        return pairs;
    }

    // ---- 2-SAT ----

    @Test
    void twoSatDemoSteps() {
        List<Step> steps = twoSatService.twoSat(TWOSAT_CLAUSES);
        assertEquals(8, steps.size());
        int[] lines = {2, 3, 3, 3, 3, 4, 4, 0};
        for (int i = 0; i < 8; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(), steps.get(0).getHighlight());
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(0, steps.get(0).getEdges().size());
        assertEquals("\u00ACx1", steps.get(0).getNodes().get(0).getLabel());
        assertEquals("x1", steps.get(0).getNodes().get(1).getLabel());
        assertEquals("\u00ACx3", steps.get(0).getNodes().get(4).getLabel());
        assertEquals("x3", steps.get(0).getNodes().get(5).getLabel());
        int[][] highlights = {
                {0, 3, 2, 1}, {1, 5, 4, 0}, {3, 4, 5, 2}, {2, 5, 4, 3}};
        for (int k = 0; k < 4; k++) {
            assertEquals(List.of(k), steps.get(1 + k).getData());
            assertEquals(ints(highlights[k]),
                    steps.get(1 + k).getHighlight());
            assertEquals(2 * (k + 1), steps.get(1 + k).getEdges().size());
        }
        assertEquals(ints(0, 3, 2, 1, 1, 5, 4, 0, 3, 4, 5, 2, 2, 5,
                4, 3), edgePairs(steps.get(4)));
        assertNull(steps.get(4).getEdges().get(0).getWeight());
        assertEquals(List.of(0), steps.get(5).getData());
        assertEquals(List.of(1, 2, 5), steps.get(5).getHighlight());
        assertEquals(List.of(1), steps.get(6).getData());
        assertEquals(List.of(0, 3, 4), steps.get(6).getHighlight());
        assertEquals(List.of(0, 1, 0), steps.get(7).getData());
        assertEquals(List.of(), steps.get(7).getHighlight());
        assertEquals(8, steps.get(7).getEdges().size());
    }

    @Test
    void twoSatUnsatAndEdgeCases() {
        List<Step> unsat = twoSatService.twoSat("1,2;1,-2;-1,2;-1,-2");
        assertEquals(7, unsat.size());
        assertEquals(List.of(0, 1, 2, 3), unsat.get(5).getHighlight());
        assertEquals(List.of(), unsat.get(6).getData());
        assertEquals(List.of(0, 1), unsat.get(6).getHighlight());
        List<Step> single = twoSatService.twoSat("1,2");
        assertEquals(7, single.size());
        assertEquals(List.of(0, 1), single.get(6).getData());
        assertEquals(1, twoSatService.twoSat(null).size());
        assertEquals(1, twoSatService.twoSat("1,1").size());
        assertEquals(1, twoSatService.twoSat("1,6").size());
        assertEquals(1, twoSatService.twoSat("0,1").size());
    }

    // ---- Hamiltonian cycle ----

    @Test
    void hamiltonianDemoSteps() {
        List<Step> steps = hamiltonianService.hamiltonian(
                HAMILTONIAN_EDGES);
        assertEquals(13, steps.size());
        int[] lines = {2, 3, 3, 3, 3, 4, 3, 4, 4, 3, 3, 3, 0};
        for (int i = 0; i < 13; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(), steps.get(0).getData());
        int[][] paths = {
                {0}, {0, 1}, {0, 1, 3}, {0, 1, 3, 2}, {0, 1, 3},
                {0, 1, 3, 4}, {0, 1, 3}, {0, 1}, {0, 1, 4},
                {0, 1, 4, 3}, {0, 1, 4, 3, 2}};
        int[] placed = {0, 1, 3, 2, 2, 4, 4, 3, 4, 3, 2};
        for (int k = 0; k < 11; k++) {
            assertEquals(ints(paths[k]), steps.get(1 + k).getData());
            assertEquals(List.of(placed[k]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(List.of(0, 1, 4, 3, 2, 0), steps.get(12).getData());
        assertEquals(List.of(), steps.get(12).getHighlight());
        assertEquals(5, steps.get(0).getNodes().size());
        assertEquals(6, steps.get(0).getEdges().size());
        assertNull(steps.get(0).getEdges().get(0).getWeight());
    }

    @Test
    void hamiltonianNoCycleAndEdgeCases() {
        List<Step> path = hamiltonianService.hamiltonian(
                List.of(List.of(0, 1), List.of(1, 2)));
        assertEquals(7, path.size());
        assertEquals(List.of(), path.get(6).getData());
        assertEquals(1, hamiltonianService.hamiltonian(null).size());
        assertEquals(1, hamiltonianService.hamiltonian(
                List.of(List.of(1, 2), List.of(2, 3),
                        List.of(1, 3))).size());
        assertEquals(1, hamiltonianService.hamiltonian(
                List.of(List.of(0, 1))).size());
    }

    // ---- Maximum independent set ----

    @Test
    void misDemoSteps() {
        List<Step> steps = misService.mis(MIS_EDGES);
        assertEquals(8, steps.size());
        int[] lines = {2, 3, 3, 3, 3, 3, 3, 0};
        for (int i = 0; i < 8; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(), steps.get(0).getData());
        int[][] values = {
                {3, 1, 0}, {4, 1, 0}, {1, 1, 2}, {5, 1, 0},
                {2, 1, 1}, {0, 4, 3}};
        for (int k = 0; k < 6; k++) {
            assertEquals(ints(values[k]), steps.get(1 + k).getData());
            assertEquals(List.of(values[k][0]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(List.of(0, 3, 4, 5), steps.get(7).getData());
        assertEquals(List.of(), steps.get(7).getHighlight());
        assertEquals(6, steps.get(0).getNodes().size());
        assertEquals(5, steps.get(0).getEdges().size());
    }

    @Test
    void misEdgeCases() {
        List<Step> single = misService.mis(List.of(List.of(0, 1)));
        assertEquals(4, single.size());
        assertEquals(List.of(0), single.get(3).getData());
        assertEquals(1, misService.mis(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0))).size());
        assertEquals(1, misService.mis(List.of(
                List.of(0, 1), List.of(2, 3))).size());
        assertEquals(1, misService.mis(null).size());
    }

    // ---- Dominating set ----

    @Test
    void dominatingSetDemoSteps() {
        List<Step> steps = dominatingSetService.dominatingSet(
                DOMINATING_EDGES);
        assertEquals(5, steps.size());
        int[] lines = {2, 3, 3, 3, 0};
        for (int i = 0; i < 5; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(0, 1, 2), steps.get(1).getData());
        assertEquals(List.of(1), steps.get(1).getHighlight());
        assertEquals(List.of(0, 1, 2, 3, 4, 5), steps.get(2).getData());
        assertEquals(List.of(4), steps.get(2).getHighlight());
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6),
                steps.get(3).getData());
        assertEquals(List.of(5), steps.get(3).getHighlight());
        assertEquals(List.of(1, 4, 5), steps.get(4).getData());
        assertEquals(List.of(), steps.get(4).getHighlight());
        assertEquals(7, steps.get(0).getNodes().size());
        assertEquals(6, steps.get(0).getEdges().size());
    }

    @Test
    void dominatingSetEdgeCases() {
        List<Step> single = dominatingSetService.dominatingSet(
                List.of(List.of(0, 1)));
        assertEquals(3, single.size());
        assertEquals(List.of(0), single.get(2).getData());
        assertEquals(1, dominatingSetService.dominatingSet(
                null).size());
    }

    // ---- Regex matching ----

    @Test
    void regexMatchDemoSteps() {
        List<Step> steps = regexMatchService.regexMatch("aab",
                List.of("c*a*b"));
        assertEquals(17, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(1, 0, 1, 0, 1, 0),
                steps.get(0).getTable().get(0));
        int[][] cells = {
                {1, 1, 0}, {1, 2, 0}, {1, 3, 1}, {1, 4, 1}, {1, 5, 0},
                {2, 1, 0}, {2, 2, 0}, {2, 3, 0}, {2, 4, 1}, {2, 5, 0},
                {3, 1, 0}, {3, 2, 0}, {3, 3, 0}, {3, 4, 0}, {3, 5, 1}};
        for (int k = 0; k < 15; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cells[k]), steps.get(1 + k).getData());
            assertEquals(List.of(), steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(16).getLine());
        assertEquals(List.of(1), steps.get(16).getData());
        assertEquals(List.of(
                List.of(1, 0, 1, 0, 1, 0), List.of(0, 0, 0, 1, 1, 0),
                List.of(0, 0, 0, 0, 1, 0), List.of(0, 0, 0, 0, 0, 1)),
                steps.get(16).getTable());
        assertNull(steps.get(16).getNodes());
        assertNull(steps.get(16).getEdges());
    }

    @Test
    void regexMatchEdgeCases() {
        List<Step> no = regexMatchService.regexMatch("ab",
                List.of("a"));
        assertEquals(4, no.size());
        assertEquals(List.of(0), no.get(3).getData());
        assertEquals(1, regexMatchService.regexMatch(null,
                List.of("a")).size());
        assertEquals(1, regexMatchService.regexMatch("aab",
                List.of("*a")).size());
        assertEquals(1, regexMatchService.regexMatch("aab",
                List.of("a**b")).size());
        assertEquals(1, regexMatchService.regexMatch("aab",
                List.of()).size());
    }

    // ---- Wildcard matching ----

    @Test
    void wildcardMatchDemoSteps() {
        List<Step> steps = wildcardMatchService.wildcardMatch("adceb",
                List.of("*a*b"));
        assertEquals(22, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(1, 1, 0, 0, 0),
                steps.get(0).getTable().get(0));
        int[][] cells = {
                {1, 1, 1}, {1, 2, 1}, {1, 3, 1}, {1, 4, 0},
                {2, 1, 1}, {2, 2, 0}, {2, 3, 1}, {2, 4, 0},
                {3, 1, 1}, {3, 2, 0}, {3, 3, 1}, {3, 4, 0},
                {4, 1, 1}, {4, 2, 0}, {4, 3, 1}, {4, 4, 0},
                {5, 1, 1}, {5, 2, 0}, {5, 3, 1}, {5, 4, 1}};
        for (int k = 0; k < 20; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cells[k]), steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(21).getLine());
        assertEquals(List.of(1), steps.get(21).getData());
        assertEquals(List.of(
                List.of(1, 1, 0, 0, 0), List.of(0, 1, 1, 1, 0),
                List.of(0, 1, 0, 1, 0), List.of(0, 1, 0, 1, 0),
                List.of(0, 1, 0, 1, 0), List.of(0, 1, 0, 1, 1)),
                steps.get(21).getTable());
    }

    @Test
    void wildcardMatchEdgeCases() {
        List<Step> no = wildcardMatchService.wildcardMatch("cb",
                List.of("?a"));
        assertEquals(6, no.size());
        assertEquals(List.of(0), no.get(5).getData());
        assertEquals(1, wildcardMatchService.wildcardMatch("adceb",
                List.of("a.b")).size());
        assertEquals(1, wildcardMatchService.wildcardMatch(null,
                List.of("*")).size());
    }

    // ---- Palindrome partitioning ----

    @Test
    void palPartitionDemoSteps() {
        List<Step> steps = palPartitionService.palPartition("aab");
        assertEquals(9, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        List<List<Integer>> pal = List.of(
                List.of(1, 1, 0), List.of(0, 1, 0), List.of(0, 0, 1));
        assertEquals(pal, steps.get(0).getTable());
        int[][] cuts = {
                {0, 0, 1, 0}, {1, 1, 1, 0}, {2, 2, 1, 0},
                {1, 2, 0, 1}, {0, 1, 1, 1}, {2, 2, 1, 1},
                {0, 2, 0, 2}};
        for (int k = 0; k < 7; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cuts[k]), steps.get(1 + k).getData());
            assertEquals(List.of(cuts[k][0], cuts[k][1]),
                    steps.get(1 + k).getHighlight());
            assertEquals(pal, steps.get(1 + k).getTable());
        }
        assertEquals(0, steps.get(8).getLine());
        assertEquals(List.of(2), steps.get(8).getData());
        assertEquals(List.of(), steps.get(8).getHighlight());
    }

    @Test
    void palPartitionEdgeCases() {
        List<Step> single = palPartitionService.palPartition("a");
        assertEquals(3, single.size());
        assertEquals(List.of(1), single.get(2).getData());
        assertEquals(1, palPartitionService.palPartition(null).size());
        assertEquals(1, palPartitionService.palPartition("").size());
    }

    // ---- Distinct subsequences ----

    @Test
    void distinctSubseqDemoSteps() {
        List<Step> steps = distinctSubseqService.distinctSubseq(
                "babgbag", List.of("bag"));
        assertEquals(23, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(), steps.get(0).getData());
        assertEquals(List.of(1, 0, 0, 0),
                steps.get(0).getTable().get(0));
        assertEquals(List.of(1, 0, 0, 0),
                steps.get(0).getTable().get(7));
        int[][] cells = {
                {1, 1, 1}, {1, 2, 0}, {1, 3, 0},
                {2, 1, 1}, {2, 2, 1}, {2, 3, 0},
                {3, 1, 2}, {3, 2, 1}, {3, 3, 0},
                {4, 1, 2}, {4, 2, 1}, {4, 3, 1},
                {5, 1, 3}, {5, 2, 1}, {5, 3, 1},
                {6, 1, 3}, {6, 2, 4}, {6, 3, 1},
                {7, 1, 3}, {7, 2, 4}, {7, 3, 5}};
        for (int k = 0; k < 21; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(cells[k]), steps.get(1 + k).getData());
        }
        assertEquals(0, steps.get(22).getLine());
        assertEquals(List.of(5), steps.get(22).getData());
        assertEquals(List.of(
                List.of(1, 0, 0, 0), List.of(1, 1, 0, 0),
                List.of(1, 1, 1, 0), List.of(1, 2, 1, 0),
                List.of(1, 2, 1, 1), List.of(1, 3, 1, 1),
                List.of(1, 3, 4, 1), List.of(1, 3, 4, 5)),
                steps.get(22).getTable());
    }

    @Test
    void distinctSubseqEdgeCases() {
        List<Step> zero = distinctSubseqService.distinctSubseq("abc",
                List.of("d"));
        assertEquals(5, zero.size());
        assertEquals(List.of(0), zero.get(4).getData());
        assertEquals(1, distinctSubseqService.distinctSubseq(null,
                List.of("a")).size());
        assertEquals(1, distinctSubseqService.distinctSubseq("abc",
                List.of()).size());
    }

    // ---- Matrix exponentiation ----

    @Test
    void matExpDemoSteps() {
        List<Step> steps = matExpService.matExp("1,1;1,0", 10);
        assertEquals(6, steps.size());
        int[] lines = {2, 3, 3, 3, 3, 0};
        for (int i = 0; i < 6; i++) {
            assertEquals(lines[i], steps.get(i).getLine());
        }
        assertEquals(List.of(10, 0), steps.get(0).getData());
        assertEquals(List.of(List.of(1, 0), List.of(0, 1)),
                steps.get(0).getTable());
        assertEquals(List.of(1, 1, 1, 0), steps.get(0).getAux());
        assertEquals(List.of(1, 0, 0, 1), nodeValues(steps.get(0)));
        assertEquals(List.of(10, 0), steps.get(1).getData());
        assertEquals(List.of(List.of(1, 0), List.of(0, 1)),
                steps.get(1).getTable());
        assertEquals(List.of(1, 1, 1, 0), steps.get(1).getAux());
        assertEquals(List.of(5, 1), steps.get(2).getData());
        assertEquals(List.of(List.of(2, 1), List.of(1, 1)),
                steps.get(2).getTable());
        assertEquals(List.of(2, 1, 1, 1), steps.get(2).getAux());
        assertEquals(List.of(2, 0), steps.get(3).getData());
        assertEquals(List.of(List.of(2, 1), List.of(1, 1)),
                steps.get(3).getTable());
        assertEquals(List.of(5, 3, 3, 2), steps.get(3).getAux());
        assertEquals(List.of(1, 1), steps.get(4).getData());
        assertEquals(List.of(List.of(89, 55), List.of(55, 34)),
                steps.get(4).getTable());
        assertEquals(List.of(34, 21, 21, 13), steps.get(4).getAux());
        assertEquals(List.of(0, 0), steps.get(5).getData());
        assertEquals(List.of(List.of(89, 55), List.of(55, 34)),
                steps.get(5).getTable());
        assertEquals(List.of(34, 21, 21, 13), steps.get(5).getAux());
        assertEquals(List.of(89, 55, 55, 34), nodeValues(steps.get(5)));
        assertEquals("0,0", steps.get(5).getNodes().get(0).getLabel());
        assertEquals("1,1", steps.get(5).getNodes().get(3).getLabel());
        assertNull(steps.get(5).getEdges());
    }

    @Test
    void matExpEdgeCases() {
        List<Step> zero = matExpService.matExp("1,1;1,0", 0);
        assertEquals(2, zero.size());
        assertEquals(List.of(List.of(1, 0), List.of(0, 1)),
                zero.get(1).getTable());
        assertEquals(1, matExpService.matExp("1,1;1", 5).size());
        assertEquals(1, matExpService.matExp("1,1;1,0", 13).size());
        assertEquals(1, matExpService.matExp("1,1;1,0", null).size());
        assertEquals(1, matExpService.matExp("10,1;1,0", 5).size());
    }

    // ---- Spiral generation ----

    @Test
    void spiralGenDemoSteps() {
        List<Step> steps = spiralGenService.spiralGen(4);
        assertEquals(18, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(0), steps.get(0).getData());
        assertEquals(ints(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0), nodeValues(steps.get(0)));
        assertEquals(List.of(0, 0, 1), steps.get(1).getData());
        assertEquals(List.of(0), steps.get(1).getHighlight());
        assertEquals(3, steps.get(1).getLine());
        assertEquals(List.of(2, 1, 16), steps.get(16).getData());
        assertEquals(List.of(9), steps.get(16).getHighlight());
        assertEquals(0, steps.get(17).getLine());
        assertEquals(List.of(16), steps.get(17).getData());
        assertEquals(List.of(1, 2, 3, 4, 12, 13, 14, 5, 11, 16, 15, 6,
                10, 9, 8, 7), nodeValues(steps.get(17)));
        assertEquals("2,1", steps.get(17).getNodes().get(9).getLabel());
        assertNull(steps.get(17).getEdges());
    }

    @Test
    void spiralGenEdgeCases() {
        List<Step> two = spiralGenService.spiralGen(2);
        assertEquals(6, two.size());
        assertEquals(List.of(1, 2, 4, 3), nodeValues(two.get(5)));
        assertEquals(1, spiralGenService.spiralGen(null).size());
        assertEquals(1, spiralGenService.spiralGen(1).size());
        assertEquals(1, spiralGenService.spiralGen(7).size());
    }

    // ---- Reshape ----

    @Test
    void reshapeDemoSteps() {
        List<Step> steps = reshapeService.reshape(RESHAPE_MATRIX, 2, 3);
        assertEquals(8, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(3, 2), steps.get(0).getData());
        assertEquals(ints(0, 0, 0, 0, 0, 0), nodeValues(steps.get(0)));
        int[][] moves = {
                {0, 0, 0, 1}, {1, 0, 1, 2}, {2, 0, 2, 3},
                {3, 1, 0, 4}, {4, 1, 1, 5}, {5, 1, 2, 6}};
        for (int k = 0; k < 6; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(moves[k]), steps.get(1 + k).getData());
            assertEquals(List.of(k), steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(7).getLine());
        assertEquals(List.of(2, 3), steps.get(7).getData());
        assertEquals(List.of(1, 2, 3, 4, 5, 6),
                nodeValues(steps.get(7)));
        assertNull(steps.get(7).getEdges());
    }

    @Test
    void reshapeEdgeCases() {
        List<Step> column = reshapeService.reshape(RESHAPE_MATRIX,
                6, 1);
        assertEquals(8, column.size());
        assertEquals(List.of(6, 1), column.get(7).getData());
        assertEquals(List.of(1, 2, 3, 4, 5, 6),
                nodeValues(column.get(7)));
        assertEquals(1, reshapeService.reshape(RESHAPE_MATRIX, 2, 2)
                .size());
        assertEquals(1, reshapeService.reshape(null, 2, 3).size());
        assertEquals(1, reshapeService.reshape(RESHAPE_MATRIX, null, 3)
                .size());
    }

    // ---- Toeplitz check ----

    @Test
    void toeplitzDemoSteps() {
        List<Step> steps = toeplitzService.toeplitz(TOEPLITZ_MATRIX);
        assertEquals(6, steps.size());
        assertEquals(2, steps.get(0).getLine());
        assertEquals(List.of(0), steps.get(0).getData());
        int[][] checks = {{1, 1, 1}, {1, 2, 1}, {2, 1, 1}, {2, 2, 1}};
        int[][] highlights = {{4, 0}, {5, 1}, {7, 3}, {8, 4}};
        for (int k = 0; k < 4; k++) {
            assertEquals(3, steps.get(1 + k).getLine());
            assertEquals(ints(checks[k]), steps.get(1 + k).getData());
            assertEquals(ints(highlights[k]),
                    steps.get(1 + k).getHighlight());
        }
        assertEquals(0, steps.get(5).getLine());
        assertEquals(List.of(1), steps.get(5).getData());
        assertEquals(List.of(1, 2, 3, 4, 1, 2, 5, 4, 1),
                nodeValues(steps.get(5)));
        assertNull(steps.get(5).getEdges());
    }

    @Test
    void toeplitzFalseAndEdgeCases() {
        List<Step> no = toeplitzService.toeplitz("1,2;2,2");
        assertEquals(3, no.size());
        assertEquals(List.of(1, 1, 0), no.get(1).getData());
        assertEquals(List.of(0), no.get(2).getData());
        assertEquals(1, toeplitzService.toeplitz(null).size());
        assertEquals(1, toeplitzService.toeplitz("1,2;3").size());
    }

    // ---- Controller validators ----

    private void assertStatus(int expected, ResponseEntity<?> response) {
        assertEquals(expected, response.getStatusCode().value());
    }

    @Test
    void twoSatController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphTwoSat(wordRequest(TWOSAT_CLAUSES)));
        assertStatus(400, c.graphTwoSat(new TraceRequest()));
        assertStatus(400, c.graphTwoSat(wordRequest("1,1")));
        assertStatus(400, c.graphTwoSat(wordRequest("1,6")));
        assertStatus(400, c.graphTwoSat(wordRequest("0,1")));
        assertStatus(400, c.graphTwoSat(wordRequest("1")));
        StringBuilder thirteen = new StringBuilder();
        for (int i = 0; i < 13; i++) {
            if (i > 0) {
                thirteen.append(';');
            }
            thirteen.append("1,2");
        }
        assertStatus(400, c.graphTwoSat(wordRequest(thirteen.toString())));
    }

    @Test
    void hamiltonianController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphHamiltonian(
                graphRequest(HAMILTONIAN_EDGES)));
        assertStatus(400, c.graphHamiltonian(new TraceRequest()));
        assertStatus(400, c.graphHamiltonian(graphRequest(
                List.of(List.of(0, 0)))));
        assertStatus(400, c.graphHamiltonian(graphRequest(
                List.of(List.of(1, 2), List.of(2, 3),
                        List.of(1, 3)))));
        assertStatus(400, c.graphHamiltonian(graphRequest(
                List.of(List.of(0, 1)))));
        assertStatus(400, c.graphHamiltonian(graphRequest(
                List.of(List.of(0, 7)))));
    }

    @Test
    void misController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphMis(graphRequest(MIS_EDGES)));
        assertStatus(400, c.graphMis(new TraceRequest()));
        assertStatus(400, c.graphMis(graphRequest(List.of(
                List.of(0, 1), List.of(1, 2), List.of(2, 0)))));
        assertStatus(400, c.graphMis(graphRequest(List.of(
                List.of(0, 1), List.of(2, 3)))));
        List<List<Integer>> nine = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            nine.add(List.of(i, i + 1));
        }
        assertStatus(400, c.graphMis(graphRequest(nine)));
    }

    @Test
    void dominatingSetController() {
        VisualizationController c = controller();
        assertStatus(200, c.graphDominatingSet(
                graphRequest(DOMINATING_EDGES)));
        assertStatus(400, c.graphDominatingSet(new TraceRequest()));
        assertStatus(400, c.graphDominatingSet(graphRequest(
                List.of(List.of(0, 8)))));
        assertStatus(400, c.graphDominatingSet(graphRequest(
                List.of(List.of(0, 0)))));
    }

    @Test
    void regexMatchController() {
        VisualizationController c = controller();
        assertStatus(200, c.regexMatch(wordWordsRequest("aab",
                List.of("c*a*b"))));
        assertStatus(400, c.regexMatch(wordWordsRequest("Aab",
                List.of("a"))));
        assertStatus(400, c.regexMatch(wordWordsRequest("abcdefghi",
                List.of("a"))));
        assertStatus(400, c.regexMatch(wordWordsRequest("aab",
                List.of("*a"))));
        assertStatus(400, c.regexMatch(wordWordsRequest("aab",
                List.of("a**b"))));
        assertStatus(400, c.regexMatch(wordWordsRequest("aab",
                List.of("a", "b"))));
        assertStatus(400, c.regexMatch(wordRequest("aab")));
        assertStatus(400, c.regexMatch(new TraceRequest()));
    }

    @Test
    void wildcardMatchController() {
        VisualizationController c = controller();
        assertStatus(200, c.wildcardMatch(wordWordsRequest("adceb",
                List.of("*a*b"))));
        assertStatus(400, c.wildcardMatch(wordWordsRequest("adceb",
                List.of("a.b"))));
        assertStatus(400, c.wildcardMatch(wordRequest("adceb")));
        assertStatus(400, c.wildcardMatch(new TraceRequest()));
    }

    @Test
    void palPartitionController() {
        VisualizationController c = controller();
        assertStatus(200, c.palPartition(wordRequest("aab")));
        assertStatus(400, c.palPartition(wordRequest("abcdefg")));
        assertStatus(400, c.palPartition(wordRequest("Aab")));
        assertStatus(400, c.palPartition(new TraceRequest()));
    }

    @Test
    void distinctSubseqController() {
        VisualizationController c = controller();
        assertStatus(200, c.distinctSubseq(wordWordsRequest("babgbag",
                List.of("bag"))));
        assertStatus(400, c.distinctSubseq(wordWordsRequest("abc",
                List.of("abcd"))));
        assertStatus(400, c.distinctSubseq(wordWordsRequest("abcdefgh",
                List.of("abcdefg"))));
        assertStatus(400, c.distinctSubseq(wordRequest("babgbag")));
        assertStatus(400, c.distinctSubseq(new TraceRequest()));
    }

    @Test
    void matExpController() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixMatExp(wordValueRequest("1,1;1,0",
                10)));
        assertStatus(400, c.matrixMatExp(wordValueRequest(
                "1,1,1;1,0,1;1,1,0", 5)));
        assertStatus(400, c.matrixMatExp(wordValueRequest("10,1;1,0",
                5)));
        assertStatus(400, c.matrixMatExp(wordValueRequest("1,1;1,0",
                13)));
        assertStatus(400, c.matrixMatExp(wordValueRequest("1,1;1,0",
                -1)));
        assertStatus(400, c.matrixMatExp(wordRequest("1,1;1,0")));
        assertStatus(400, c.matrixMatExp(new TraceRequest()));
    }

    @Test
    void spiralGenController() {
        VisualizationController c = controller();
        TraceRequest ok = new TraceRequest();
        ok.setValue(4);
        assertStatus(200, c.matrixSpiralGen(ok));
        TraceRequest one = new TraceRequest();
        one.setValue(1);
        assertStatus(400, c.matrixSpiralGen(one));
        TraceRequest seven = new TraceRequest();
        seven.setValue(7);
        assertStatus(400, c.matrixSpiralGen(seven));
        assertStatus(400, c.matrixSpiralGen(new TraceRequest()));
    }

    @Test
    void reshapeController() {
        VisualizationController c = controller();
        TraceRequest ok = wordValueRequest(RESHAPE_MATRIX, 2);
        ok.setTarget(3);
        assertStatus(200, c.matrixReshape(ok));
        TraceRequest mismatch = wordValueRequest(RESHAPE_MATRIX, 2);
        mismatch.setTarget(2);
        assertStatus(400, c.matrixReshape(mismatch));
        TraceRequest zero = wordValueRequest(RESHAPE_MATRIX, 0);
        zero.setTarget(6);
        assertStatus(400, c.matrixReshape(zero));
        assertStatus(400, c.matrixReshape(new TraceRequest()));
    }

    @Test
    void toeplitzController() {
        VisualizationController c = controller();
        assertStatus(200, c.matrixToeplitz(wordRequest(TOEPLITZ_MATRIX)));
        assertStatus(400, c.matrixToeplitz(wordRequest("1,2;3")));
        assertStatus(400, c.matrixToeplitz(new TraceRequest()));
    }

    // ---- Endpoints 170 vs 170 (reflection) ----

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
        assertEquals(170, ctrl.size());
        assertEquals(170, homeSet.size());
        assertEquals(ctrl, homeSet);
        for (String p : List.of("/api/graph/twosat",
                "/api/graph/hamiltonian", "/api/graph/mis",
                "/api/graph/dominatingset", "/api/dp/regexmatch",
                "/api/dp/wildcardmatch", "/api/dp/palpartition",
                "/api/dp/distinctsubseq", "/api/matrix/matexp",
                "/api/matrix/spiralgen", "/api/matrix/reshape",
                "/api/matrix/toeplitz")) {
            assertTrue(ctrl.contains(p), p);
        }
    }
}
