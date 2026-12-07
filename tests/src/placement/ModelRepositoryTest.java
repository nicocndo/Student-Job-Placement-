package placement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ModelRepositoryTest {
    private static final double DELTA = 1e-9;

    @TempDir
    Path tempDir;

    @Test
    void savedModelGivesSamePredictionsAfterLoading() throws IOException {
        RandomForestModel model = new RandomForestModel(15, 5, 2, TestData.SEED);
        model.train(TestData.toyDataset());
        ModelRepository repository = new ModelRepository(tempDir.resolve("test.model").toString());

        repository.saveModel(model);
        PlacementModel loaded = repository.loadModel();

        assertTrue(loaded.isTrained());
        for (StudentProfile p : TestData.toyDataset().getRecords()) {
            assertEquals(model.predictProbability(p.toFeatureArray()), loaded.predictProbability(p.toFeatureArray()), DELTA);
        }
    }

    @Test
    void loadPreprocessingConfigReturnsSavedScalers() throws IOException {
        DataPreprocessor preprocessor = new DataPreprocessor();
        preprocessor.fit(TestData.toyDataset());
        ModelRepository repository = new ModelRepository(tempDir.resolve("test.model").toString());

        repository.saveConfig(preprocessor.getConfiguration());
        PreprocessingConfig loaded = repository.loadPreprocessingConfig();

        Scaler gpa = loaded.getScalers().get(StudentProfile.GPA);
        assertEquals(2.6, gpa.getMin(), DELTA);
        assertEquals(3.56, gpa.getMax(), DELTA);
    }

    @Test
    void untrainedModelCannotBeSaved() {
        ModelRepository repository = new ModelRepository(tempDir.resolve("x.model").toString());
        assertThrows(IllegalArgumentException.class,
                () -> repository.saveModel(new RandomForestModel(5, 3, 2, 1L)));
    }

    @Test
    void loadingMissingFileThrows() {
        ModelRepository repository = new ModelRepository(tempDir.resolve("missing.model").toString());
        assertThrows(IOException.class, repository::loadModel);
        assertThrows(IOException.class, repository::loadPreprocessingConfig);
    }
}
