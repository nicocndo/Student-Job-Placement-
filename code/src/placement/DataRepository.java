package placement;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads student records from the Kaggle placement CSV file and serves them to the services. */
public class DataRepository {
    private static final String ID_COLUMN = "StudentID";

    private String datasetPath;
    private Dataset rawData;
    private int skippedRowCount;

    /** Loads the CSV file and keeps it as the raw data. */
    public Dataset loadDataset(String path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Path.of(path))) {
            Dataset data = parse(reader);
            datasetPath = path;
            rawData = data;
            return data;
        }
    }

    /** Parses CSV text. Columns are found by header name, so column order does not matter. */
    public Dataset parse(BufferedReader reader) throws IOException {
        skippedRowCount = 0;
        String header = reader.readLine();
        if (header == null) {
            throw new IOException("The CSV file is empty.");
        }

        Map<String, Integer> columns = new HashMap<>();
        String[] headerParts = header.split(",");
        for (int i = 0; i < headerParts.length; i++) {
            columns.put(headerParts[i].trim(), i);
        }
        for (String feature : StudentProfile.FEATURE_NAMES) {
            requireColumn(columns, feature);
        }
        requireColumn(columns, StudentProfile.PLACEMENT_STATUS);

        Encoder statusEncoder = Encoder.placementStatus();
        Dataset data = new Dataset();
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split(",");
            try {
                String id = columns.containsKey(ID_COLUMN) ? parts[columns.get(ID_COLUMN)].trim() : "";
                double gpa = Double.parseDouble(parts[columns.get(StudentProfile.CGPA)].trim());
                int internships = Integer.parseInt(parts[columns.get(StudentProfile.INTERNSHIPS)].trim());
                int projects = Integer.parseInt(parts[columns.get(StudentProfile.PROJECTS)].trim());
                double aptitude = Double.parseDouble(parts[columns.get(StudentProfile.APTITUDE_TEST_SCORE)].trim());
                double softSkills = Double.parseDouble(parts[columns.get(StudentProfile.SOFT_SKILLS_RATING)].trim());
                boolean placed = statusEncoder.encode(parts[columns.get(StudentProfile.PLACEMENT_STATUS)]) == 1;
                data.add(new StudentProfile(id, gpa, internships, projects, aptitude, softSkills, placed));
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                skippedRowCount++; // malformed row: skip it
            }
        }
        return data;
    }

    /** All values of one column as text, e.g. getTrainingDataset("CGPA") -> ["7.5", "8.9", ...]. */
    public List<String> getTrainingDataset(String attribute) {
        requireLoaded();
        List<String> values = new ArrayList<>();
        for (StudentProfile p : rawData.getRecords()) {
            if (StudentProfile.PLACEMENT_STATUS.equals(attribute)) {
                values.add(p.isPlaced() ? "Placed" : "NotPlaced");
            } else {
                values.add(StudentProfile.formatValue(p.getFeature(attribute)));
            }
        }
        return values;
    }

    /** Only the Placed students: shows what a successful profile looks like. */
    public Dataset getRecommendationTrainingData() {
        requireLoaded();
        Dataset placed = new Dataset();
        for (StudentProfile p : rawData.getRecords()) {
            if (p.isPlaced()) {
                placed.add(p);
            }
        }
        return placed;
    }

    /** All records, used to train the prediction model. */
    public Dataset getPlacementPredictionTrainingData() {
        requireLoaded();
        return new Dataset(rawData.getRecords());
    }

    /** All records; the What-If simulation reuses the prediction model trained on them. */
    public Dataset getSimulationTrainingData() {
        requireLoaded();
        return new Dataset(rawData.getRecords());
    }

    public String getDatasetPath() { return datasetPath; }

    /** Number of malformed rows skipped by the last load. */
    public int getSkippedRowCount() { return skippedRowCount; }

    private void requireLoaded() {
        if (rawData == null) {
            throw new IllegalStateException("No dataset loaded. Call loadDataset first.");
        }
    }

    private static void requireColumn(Map<String, Integer> columns, String name) throws IOException {
        if (!columns.containsKey(name)) {
            throw new IOException("CSV is missing required column: " + name);
        }
    }
}
