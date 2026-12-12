package placement;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** UT-02 - DataPreprocessor::splitRecords(). */
class DataPreprocessorTest {
    private final DataPreprocessor preprocessor = new DataPreprocessor();

    @Test
    void splits100RecordsInto80TrainingAnd20Testing() {
        Dataset records = hundredRecords();

        DataPreprocessor.DataSplit split = preprocessor.splitRecords(records, 0.80, TestData.SEED);
        List<String> trainIds = TestData.ids(split.getTrainingSet());
        List<String> testIds = TestData.ids(split.getTestSet());

        assertEquals(80, split.getTrainingSet().size());
        assertEquals(20, split.getTestSet().size());
        assertTrue(Collections.disjoint(trainIds, testIds));
        Set<String> all = new HashSet<>(trainIds);
        all.addAll(testIds);
        assertEquals(100, all.size());

        DataPreprocessor.DataSplit again = preprocessor.splitRecords(records, 0.80, TestData.SEED);
        assertEquals(trainIds, TestData.ids(again.getTrainingSet()));
        assertEquals(testIds, TestData.ids(again.getTestSet()));
    }

    @Test
    void ratio001Gives1TrainingAnd99Testing() {
        DataPreprocessor.DataSplit split = preprocessor.splitRecords(hundredRecords(), 0.01, TestData.SEED);
        assertEquals(1, split.getTrainingSet().size());
        assertEquals(99, split.getTestSet().size());
    }

    @Test
    void ratio099Gives99TrainingAnd1Testing() {
        DataPreprocessor.DataSplit split = preprocessor.splitRecords(hundredRecords(), 0.99, TestData.SEED);
        assertEquals(99, split.getTrainingSet().size());
        assertEquals(1, split.getTestSet().size());
    }

    @Test
    void ratio0Or1IsRejected() {
        assertThrows(IllegalArgumentException.class, () -> preprocessor.splitRecords(hundredRecords(), 0, TestData.SEED));
        assertThrows(IllegalArgumentException.class, () -> preprocessor.splitRecords(hundredRecords(), 1, TestData.SEED));
    }

    /** 100 valid records with unique StudentIDs, half Placed. */
    private static Dataset hundredRecords() {
        Dataset data = new Dataset();
        for (int i = 1; i <= 100; i++) {
            data.add(new StudentProfile("S" + i, 2.6 + (i % 10) * 0.1, i % 3, i % 4, i % 4, 3.0 + (i % 18) * 0.1,
                    i % 2 == 0, i % 3 == 0, i % 2 == 0));
        }
        return data;
    }
}
