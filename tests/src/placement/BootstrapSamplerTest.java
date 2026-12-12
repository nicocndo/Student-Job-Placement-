package placement;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** UT-03 - BootstrapSampler::createSample(). */
class BootstrapSamplerTest {
    private final BootstrapSampler sampler = new BootstrapSampler();

    @Test
    void samplesWithReplacementFromPredeterminedDraws() {
        Dataset training = TestData.toyDataset(); // positions 0-9 = IDs 2, 3, 4, 8, 9, 10, 23, 24, 39, 43
        int[] draws = {0, 1, 2, 3, 4, 5, 6, 7, 8, 8};  // the plan's 1-based [1..9, 9], written 0-based

        Dataset sample = sampler.createSample(training, draws);
        List<String> sampleIds = TestData.ids(sample);

        assertEquals(10, sample.size());
        assertEquals(2, Collections.frequency(sampleIds, "39"));
        assertFalse(sampleIds.contains("43"));
        assertTrue(TestData.ids(training).containsAll(sampleIds));
    }

    @Test
    void trainingSetOfOneRecordGivesThatRecord() {
        Dataset one = new Dataset(List.of(TestData.profile("39")));

        Dataset sample = sampler.createSample(one, TestData.SEED);

        assertEquals(List.of("39"), TestData.ids(sample));
    }

    @Test
    void emptyTrainingSetIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> sampler.createSample(new Dataset(), TestData.SEED));
    }
}
