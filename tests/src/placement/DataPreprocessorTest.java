package placement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DataPreprocessorTest {
    private static final double DELTA = 1e-9;
    private DataPreprocessor preprocessor;
    private Dataset data;

    @BeforeEach
    void setUp() {
        preprocessor = new DataPreprocessor();
        data = TestData.toyDataset();
    }

    // ---------------------------------------------------------------- validateData

    @Test
    void validateDataKeepsAllValidRecords() {
        assertEquals(20, preprocessor.validateData(data).size());
    }

    @Test
    void validateDataRemovesInvalidRecords() {
        Dataset withBad = TestData.toyDataset();
        withBad.add(new StudentProfile(4.4, 1, 1, 80, 4.0, true));    // GPA > 4.0
        withBad.add(new StudentProfile(3.2, -1, 1, 80, 4.0, true));   // negative internships
        withBad.add(new StudentProfile(3.2, 1, -2, 80, 4.0, true));   // negative projects
        withBad.add(new StudentProfile(3.2, 1, 1, 150, 4.0, true));   // aptitude > 100
        withBad.add(new StudentProfile(3.2, 1, 1, 80, 6.0, true));    // soft skills > 5
        withBad.add(new StudentProfile(Double.NaN, 1, 1, 80, 4.0, true));

        assertEquals(20, preprocessor.validateData(withBad).size());
    }

    @Test
    void validateDataAcceptsBoundaryValues() {
        assertTrue(preprocessor.isValid(new StudentProfile(0, 0, 0, 0, 0)));
        assertTrue(preprocessor.isValid(new StudentProfile(4, 5, 5, 100, 5)));
    }

    @Test
    void validateDataRejectsNull() {
        assertThrows(IllegalArgumentException.class, () -> preprocessor.validateData(null));
    }

    // ---------------------------------------------------------------- stratifiedSplit

    @Test
    void stratifiedSplitIs80By20() {
        DataPreprocessor.DataSplit split = preprocessor.stratifiedSplit(data, 0.8, TestData.SEED);

        assertEquals(16, split.getTrainingSet().size());
        assertEquals(4, split.getTestSet().size());
    }

    @Test
    void stratifiedSplitKeepsClassRatio() {
        DataPreprocessor.DataSplit split = preprocessor.stratifiedSplit(data, 0.8, TestData.SEED);

        assertEquals(8, split.getTrainingSet().countPlaced());
        assertEquals(2, split.getTestSet().countPlaced());
    }

    @Test
    void stratifiedSplitHasNoOverlapAndLosesNothing() {
        DataPreprocessor.DataSplit split = preprocessor.stratifiedSplit(data, 0.8, TestData.SEED);

        Set<StudentProfile> train = new HashSet<>(split.getTrainingSet().getRecords());
        for (StudentProfile p : split.getTestSet().getRecords()) {
            assertFalse(train.contains(p), "A record is in both train and test sets");
        }
        Set<StudentProfile> all = new HashSet<>(train);
        all.addAll(split.getTestSet().getRecords());
        assertEquals(new HashSet<>(data.getRecords()), all);
    }

    @Test
    void stratifiedSplitIsReproducibleWithSameSeed() {
        DataPreprocessor.DataSplit a = preprocessor.stratifiedSplit(data, 0.8, TestData.SEED);
        DataPreprocessor.DataSplit b = preprocessor.stratifiedSplit(data, 0.8, TestData.SEED);

        assertEquals(a.getTrainingSet().getRecords(), b.getTrainingSet().getRecords());
        assertEquals(a.getTestSet().getRecords(), b.getTestSet().getRecords());
    }

    @Test
    void stratifiedSplitChangesWithDifferentSeed() {
        DataPreprocessor.DataSplit a = preprocessor.stratifiedSplit(data, 0.8, 1L);
        DataPreprocessor.DataSplit b = preprocessor.stratifiedSplit(data, 0.8, 2L);

        assertNotEquals(a.getTestSet().getRecords(), b.getTestSet().getRecords());
    }

    @Test
    void stratifiedSplitRejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> preprocessor.stratifiedSplit(data, 0.0, 1L));
        assertThrows(IllegalArgumentException.class, () -> preprocessor.stratifiedSplit(data, 1.0, 1L));
        assertThrows(IllegalArgumentException.class, () -> preprocessor.stratifiedSplit(new Dataset(), 0.8, 1L));
    }

    // ---------------------------------------------------------------- fit / transform

    @Test
    void fitLearnsMinAndMax() {
        Dataset returned = preprocessor.fit(data);

        assertSame(data, returned);
        assertTrue(preprocessor.isFitted());
        Scaler gpa = preprocessor.getConfiguration().getScalers().get(StudentProfile.GPA);
        assertEquals(2.6, gpa.getMin(), DELTA);
        assertEquals(3.56, gpa.getMax(), DELTA);
    }

    @Test
    void transformScalesContinuousFeaturesToZeroOne() {
        Dataset scaled = preprocessor.fitTransform(data);

        StudentProfile lowest = scaled.get(10);  // N1: GPA 2.6 = minimum
        StudentProfile highest = scaled.get(7);  // P8: GPA 3.56 = maximum
        assertEquals(0.0, lowest.getGpa(), DELTA);
        assertEquals(1.0, highest.getGpa(), DELTA);
        assertEquals((3.28 - 2.6) / (3.56 - 2.6), scaled.get(1).getGpa(), DELTA);
    }

    @Test
    void transformKeepsCountsLabelsAndOriginalData() {
        Dataset scaled = preprocessor.fitTransform(data);

        assertEquals(data.get(1).getInternships(), scaled.get(1).getInternships());
        assertEquals(data.get(1).getProjects(), scaled.get(1).getProjects());
        assertEquals(data.get(1).isPlaced(), scaled.get(1).isPlaced());
        assertEquals("P2", scaled.get(1).getStudentId());
        assertEquals(3.28, data.get(1).getGpa(), DELTA); // original unchanged
    }

    @Test
    void transformBeforeFitThrows() {
        assertThrows(IllegalStateException.class, () -> preprocessor.transform(data));
    }

    @Test
    void transformWithPipelineValidatesThenTransforms() {
        preprocessor.fit(data);
        Dataset newData = new Dataset();
        newData.add(new StudentProfile(3.08, 1, 2, 80, 4.0));
        newData.add(new StudentProfile(4.8, 1, 2, 80, 4.0)); // invalid: GPA > 4.0

        Dataset result = preprocessor.transformWithPipeline(newData);

        assertEquals(1, result.size());
        assertEquals((3.08 - 2.6) / (3.56 - 2.6), result.get(0).getGpa(), DELTA);
    }

    @Test
    void transformProfileMatchesTransform() {
        preprocessor.fit(data);
        StudentProfile p = new StudentProfile(3.08, 1, 2, 80, 4.0);

        double[] features = preprocessor.transformProfile(p);

        assertArrayEquals(preprocessor.transform(new Dataset(java.util.List.of(p))).get(0).toFeatureArray(),
                features, DELTA);
    }

    @Test
    void unfittedTransformProfileReturnsRawValues() {
        StudentProfile p = new StudentProfile(3.08, 1, 2, 80, 4.0);
        assertArrayEquals(p.toFeatureArray(), preprocessor.transformProfile(p), DELTA);
    }

    @Test
    void encodesPlacementStatus() {
        assertEquals(1, preprocessor.encode(StudentProfile.PLACEMENT_STATUS, "Placed"));
        assertEquals(0, preprocessor.encode(StudentProfile.PLACEMENT_STATUS, "NotPlaced"));
        assertThrows(IllegalArgumentException.class,
                () -> preprocessor.encode(StudentProfile.PLACEMENT_STATUS, "Maybe"));
    }
}
