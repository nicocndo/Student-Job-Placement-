package placement;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Settings learned by DataPreprocessor.fit(): one Scaler per continuous feature.
 * It is saved next to the model so new input is transformed exactly like the training data.
 */
public class PreprocessingConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Scaler> scalers;

    public PreprocessingConfig() {
        this(new LinkedHashMap<>());
    }

    public PreprocessingConfig(Map<String, Scaler> scalers) {
        this.scalers = new LinkedHashMap<>(scalers);
    }

    public Map<String, Scaler> getScalers() {
        return Collections.unmodifiableMap(scalers);
    }

    public boolean isFitted() {
        return !scalers.isEmpty();
    }
}
