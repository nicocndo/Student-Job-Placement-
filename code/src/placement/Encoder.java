package placement;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Turns a category (text) into a number, e.g. "NotPlaced" -> 0, "Placed" -> 1. */
public class Encoder implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Integer> codes = new LinkedHashMap<>();

    /** The first category gets code 0, the next 1, and so on. */
    public Encoder(String... categories) {
        for (String category : categories) {
            codes.put(category.trim().toLowerCase(), codes.size());
        }
    }

    /** Encoder for the PlacementStatus column: NotPlaced = 0, Placed = 1. */
    public static Encoder placementStatus() {
        return new Encoder("NotPlaced", "Placed");
    }

    /** Encoder for the Yes/No columns: No = 0, Yes = 1. */
    public static Encoder yesNo() {
        return new Encoder("No", "Yes");
    }

    public int encode(String category) {
        Integer code = category == null ? null : codes.get(category.trim().toLowerCase());
        if (code == null) {
            throw new IllegalArgumentException("Unknown category: " + category);
        }
        return code;
    }
}
