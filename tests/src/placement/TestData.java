package placement;

/** Shared test data: a small 20-record toy dataset (10 Placed, 10 NotPlaced). */
public final class TestData {
    public static final long SEED = 42L;

    private TestData() {
    }

    /**
     * CGPA separates the two classes perfectly (NotPlaced <= 7.4, Placed >= 8.0).
     * The other features overlap, so CGPA is the clear best first split.
     */
    public static Dataset toyDataset() {
        Dataset data = new Dataset();
        // Placed
        data.add(new StudentProfile("P1", 8.0, 1, 2, 85, 4.5, true));
        data.add(new StudentProfile("P2", 8.2, 2, 3, 88, 4.7, true));
        data.add(new StudentProfile("P3", 8.4, 1, 3, 90, 4.8, true));
        data.add(new StudentProfile("P4", 8.5, 2, 2, 82, 4.6, true));
        data.add(new StudentProfile("P5", 8.6, 0, 3, 86, 4.4, true));
        data.add(new StudentProfile("P6", 8.7, 2, 3, 89, 4.8, true));
        data.add(new StudentProfile("P7", 8.8, 1, 2, 84, 4.5, true));
        data.add(new StudentProfile("P8", 8.9, 2, 3, 90, 4.7, true));
        data.add(new StudentProfile("P9", 8.3, 1, 1, 78, 4.2, true));
        data.add(new StudentProfile("P10", 8.1, 0, 2, 80, 4.3, true));
        // NotPlaced
        data.add(new StudentProfile("N1", 6.5, 0, 1, 60, 3.5, false));
        data.add(new StudentProfile("N2", 6.7, 1, 1, 65, 3.8, false));
        data.add(new StudentProfile("N3", 6.8, 0, 0, 70, 3.9, false));
        data.add(new StudentProfile("N4", 6.9, 1, 2, 72, 4.0, false));
        data.add(new StudentProfile("N5", 7.0, 0, 1, 68, 3.6, false));
        data.add(new StudentProfile("N6", 7.1, 1, 1, 75, 4.1, false));
        data.add(new StudentProfile("N7", 7.2, 0, 2, 62, 3.4, false));
        data.add(new StudentProfile("N8", 7.3, 1, 1, 79, 4.4, false));
        data.add(new StudentProfile("N9", 7.4, 2, 2, 81, 4.0, false));
        data.add(new StudentProfile("N10", 7.0, 0, 0, 66, 3.7, false));
        return data;
    }

    /** Same 20 records as CSV text (columns in the Kaggle order). */
    public static String toyCsv() {
        StringBuilder csv = new StringBuilder("StudentID,CGPA,Internships,Projects,Workshops/Certifications,"
                + "AptitudeTestScore,SoftSkillsRating,ExtracurricularActivities,PlacementTraining,"
                + "SSC_Marks,HSC_Marks,PlacementStatus\n");
        for (StudentProfile p : toyDataset().getRecords()) {
            csv.append(String.format("%s,%s,%d,%d,1,%s,%s,Yes,Yes,70,70,%s%n",
                    p.getStudentId(), p.getGpa(), p.getInternships(), p.getProjects(),
                    p.getAptitudeScore(), p.getSoftSkillsRating(), p.isPlaced() ? "Placed" : "NotPlaced"));
        }
        return csv.toString();
    }

    public static StudentProfile strongStudent() {
        return new StudentProfile(8.7, 2, 3, 90, 4.8);
    }

    public static StudentProfile weakStudent() {
        return new StudentProfile(6.6, 0, 1, 62, 3.5);
    }

    /** Fake model for service tests: probability = CGPA / 10, Placed if probability > 0.5. */
    public static class CgpaModel implements PlacementModel {
        private static final long serialVersionUID = 1L;
        private boolean trained;

        public CgpaModel(boolean trained) {
            this.trained = trained;
        }

        @Override
        public void train(Dataset trainData) {
            trained = true;
        }

        @Override
        public double predictProbability(double[] features) {
            return features[0] / 10.0;
        }

        @Override
        public int predictClass(double[] features) {
            return predictProbability(features) > 0.5 ? PLACED : NOT_PLACED;
        }

        @Override
        public boolean isTrained() {
            return trained;
        }
    }
}
