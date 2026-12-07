package placement;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BootstrapSamplerTest {
    private final BootstrapSampler sampler = new BootstrapSampler();
    private final Dataset data = TestData.toyDataset();

    @Test
    void sampleHasSameSizeAsData() {
        assertEquals(data.size(), sampler.createSample(data, TestData.SEED).size());
    }

    @Test
    void sampleOnlyContainsOriginalRecords() {
        for (StudentProfile p : sampler.createSample(data, TestData.SEED).getRecords()) {
            assertTrue(data.getRecords().contains(p));
        }
    }

    @Test
    void sampleIsDrawnWithReplacement() {
        Dataset sample = sampler.createSample(data, TestData.SEED);
        // With replacement, some records repeat, so there are fewer unique records
        assertTrue(new HashSet<>(sample.getRecords()).size() < data.size());
    }

    @Test
    void sameSeedGivesSameSample() {
        assertEquals(sampler.createSample(data, TestData.SEED).getRecords(),
                sampler.createSample(data, TestData.SEED).getRecords());
    }

    @Test
    void differentSeedGivesDifferentSample() {
        assertNotEquals(sampler.createSample(data, 1L).getRecords(), sampler.createSample(data, 2L).getRecords());
    }

    @Test
    void doesNotModifyOriginalData() {
        List<StudentProfile> before = List.copyOf(data.getRecords());
        sampler.createSample(data, TestData.SEED);
        assertEquals(before, data.getRecords());
    }

    @Test
    void emptyDataThrows() {
        assertThrows(IllegalArgumentException.class, () -> sampler.createSample(new Dataset(), 1L));
    }
}
