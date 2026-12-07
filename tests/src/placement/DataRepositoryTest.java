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
        assertEquals(8.0, first.getGpa(), 1e-9);
        assertEquals(85, first.getAptitudeScore(), 1e-9);
        assertTrue(first.isPlaced());
        assertEquals(csvPath, repository.getDatasetPath());
    }

    @Test
    void malformedRowsAreSkipped() throws IOException {
        Path csv = tempDir.resolve("bad.csv");
        Files.writeString(csv, TestData.toyCsv() + "X,abc,1,1,1,70,4,Yes,Yes,70,70,Placed\n"
                + "Y,7.0,1,1,1,70,4,Yes,Yes,70,70,Maybe\n");

        Dataset data = repository.loadDataset(csv.toString());

        assertEquals(20, data.size());
        assertEquals(2, repository.getSkippedRowCount());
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

        List<String> cgpa = repository.getTrainingDataset(StudentProfile.CGPA);
        List<String> status = repository.getTrainingDataset(StudentProfile.PLACEMENT_STATUS);

        assertEquals(20, cgpa.size());
        assertEquals("8", cgpa.get(0));
        assertEquals("8.2", cgpa.get(1));
        assertEquals("Placed", status.get(0));
        assertEquals("NotPlaced", status.get(19));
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
        assertThrows(IllegalStateException.class, () -> repository.getTrainingDataset(StudentProfile.CGPA));
    }
}
