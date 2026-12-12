package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PlacementControllerTest {
    private static final double DELTA = 1e-9;

    @TempDir
    Path tempDir;

    private PlacementController controller;

    @BeforeEach
    void setUp() {
        controller = new PlacementController();
    }

    @Test
    void trainModelMakesModelReady() {
        assertFalse(controller.isModelReady());

        TrainingResult result = controller.trainModel(TestData.toyDataset(), 15, 5, TestData.SEED);

        assertTrue(controller.isModelReady());
        assertEquals(1.0, result.getAccuracy(), DELTA);
    }

    @Test
    void loadDatasetThenTrainFromCsv() throws IOException {
        Path csv = tempDir.resolve("toy.csv");
        Files.writeString(csv, TestData.toyCsv());

        Dataset data = controller.loadDataset(csv.toString());
        TrainingResult result = controller.trainModel(data, 15, 5, TestData.SEED);

        assertEquals(20, result.getTrainingSize() + result.getTestSize());
    }

    @Test
    void predictPlacementUsesTrainedModel() {
        controller.trainModel(TestData.toyDataset(), 15, 5, TestData.SEED);

        assertTrue(controller.predictPlacement(TestData.strongStudent()).isPlaced());
        assertFalse(controller.predictPlacement(TestData.weakStudent()).isPlaced());
    }

    @Test
    void predictPlacementWithoutModelThrows() {
        assertThrows(IllegalStateException.class, () -> controller.predictPlacement(TestData.strongStudent()));
    }

    @Test
    void getRecommendationWorksWithoutModel() {
        assertEquals(7, controller.getRecommendation(TestData.weakStudent()).getRecommendations().size());
    }

    @Test
    void simulateWhatIfUsesTrainedModelAndKeepsProfiles() {
        controller.trainModel(TestData.toyDataset(), 15, 5, TestData.SEED);
        StudentProfile weak = TestData.weakStudent();
        StudentProfile improved = weak.copy();
        improved.setAttribute(StudentProfile.GPA, 3.52); // a GPA the toy model sees as "placed"

        SimulationResult result = controller.simulateWhatIf(weak, improved);

        assertTrue(result.getModifiedProbability() > result.getOriginalProbability());
        assertEquals(1, result.getScenario().size());
        assertEquals(2.64, weak.getGpa(), DELTA);
    }

    @Test
    void trainDefaultModelUsesTheBundledDataset() throws IOException {
        TrainingResult result = controller.trainDefaultModel();

        assertTrue(controller.isModelReady());
        assertEquals(10000, result.getTrainingSize() + result.getTestSize());
        assertTrue(result.getAccuracy() > 0.7, "accuracy was " + result.getAccuracy());
    }

    @Test
    void savedAndLoadedModelGivesSamePredictions() throws IOException {
        controller.trainModel(TestData.toyDataset(), 15, 5, TestData.SEED);
        String path = tempDir.resolve("placement.model").toString();
        double before = controller.predictPlacement(TestData.strongStudent()).getProbability();

        controller.saveModel(path);
        PlacementController other = new PlacementController();
        other.loadModel(path);

        assertEquals(before, other.predictPlacement(TestData.strongStudent()).getProbability(), DELTA);
    }
}
