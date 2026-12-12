package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataRepositoryTest {
    @TempDir
    Path tempDir;

    private DataRepository repository;
    private String csvPath;

    @BeforeEach
    void setUp() throws IOException {
        repository = new DataRepository();
        Path csv = tempDir.resolve("toy.csv");
        Files.writeString(csv, TestData.toyCsv());
        csvPath = csv.toString();
    }

    @Test
    void loadDatasetReadsAllRows() throws IOException {
        Dataset data = repository.loadDataset(csvPath);

        assertEquals(20, data.size());
        assertEquals(10, data.countPlaced());
        StudentProfile first = data.get(0);
        assertEquals("P1", first.getStudentId());
        assertEquals(3.2, first.getGpa(), 1e-9); // CSV CGPA 8.0 -> GPA 3.2
        assertEquals(2, first.getWorkshops());
        assertTrue(first.hasExtracurricularActivities());
        assertTrue(first.hasPlacementTraining());
        assertFalse(data.get(10).hasExtracurricularActivities()); // N1
        assertTrue(first.isPlaced());
        assertEquals(csvPath, repository.getDatasetPath());
    }

    @Test
    void convertsTenPointCgpaToFourPointGpa() {
        assertEquals(4.0, DataRepository.toFourPointScale(10.0), 1e-9);
        assertEquals(3.2, DataRepository.toFourPointScale(8.0), 1e-9);
        assertEquals(3.28, DataRepository.toFourPointScale(8.2), 1e-9);
        assertEquals(2.6, DataRepository.toFourPointScale(6.5), 1e-9);
        assertEquals(0.0, DataRepository.toFourPointScale(0.0), 1e-9);
    }

    @Test
    void loadDefaultDatasetFindsTheBundledCsv() throws IOException {
        Dataset data = repository.loadDefaultDataset();

        assertEquals(10000, data.size());
        assertEquals(10000, repository.getPlacementPredictionTrainingData().size());
    }

    @Test
    void malformedRowsAreSkipped() throws IOException {
        Path csv = tempDir.resolve("bad.csv");
        Files.writeString(csv, TestData.toyCsv() + "X,abc,1,1,1,70,4,Yes,Yes,70,70,Placed\n"
                + "Y,7.0,1,1,1,70,4,Yes,Yes,70,70,Maybe\n"
                + "Z,7.0,1,1,1,70,4,Sometimes,Yes,70,70,Placed\n");

        Dataset data = repository.loadDataset(csv.toString());

        assertEquals(20, data.size());
        assertEquals(3, repository.getSkippedRowCount());
    }

    @Test
    void missingColumnThrows() throws IOException {
        Path csv = tempDir.resolve("missing.csv");
        Files.writeString(csv, "CGPA,Internships\n7.0,1\n");
        assertThrows(IOException.class, () -> repository.loadDataset(csv.toString()));
    }

    @Test
    void getTrainingDatasetReturnsOneColumn() throws IOException {
        repository.loadDataset(csvPath);

        List<String> gpa = repository.getTrainingDataset(StudentProfile.GPA);
        List<String> status = repository.getTrainingDataset(StudentProfile.PLACEMENT_STATUS);

        assertEquals(20, gpa.size());
        assertEquals("3.2", gpa.get(0));
        assertEquals("3.28", gpa.get(1));
        assertEquals("Placed", status.get(0));
        assertEquals("NotPlaced", status.get(19));
        List<String> interviewPrep = repository.getTrainingDataset(StudentProfile.PLACEMENT_TRAINING);
        assertEquals("Yes", interviewPrep.get(0));
        assertEquals("No", interviewPrep.get(10));
    }

    @Test
    void getRecommendationTrainingDataReturnsOnlyPlaced() throws IOException {
        repository.loadDataset(csvPath);

        Dataset placed = repository.getRecommendationTrainingData();

        assertEquals(10, placed.size());
        assertEquals(10, placed.countPlaced());
    }

    @Test
    void predictionAndSimulationDataContainAllRecords() throws IOException {
        repository.loadDataset(csvPath);

        assertEquals(20, repository.getPlacementPredictionTrainingData().size());
        assertEquals(20, repository.getSimulationTrainingData().size());
    }

    @Test
    void gettersBeforeLoadingThrow() {
        assertThrows(IllegalStateException.class, () -> repository.getPlacementPredictionTrainingData());
        assertThrows(IllegalStateException.class, () -> repository.getTrainingDataset(StudentProfile.GPA));
    }
}
