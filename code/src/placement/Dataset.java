package placement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A list of student records. */
public class Dataset {
    private final List<StudentProfile> records;

    public Dataset() {
        this.records = new ArrayList<>();
    }

    public Dataset(List<StudentProfile> records) {
        this.records = new ArrayList<>(records);
    }

    public void add(StudentProfile profile) {
        records.add(profile);
    }

    /** Read-only view of the records. */
    public List<StudentProfile> getRecords() {
        return Collections.unmodifiableList(records);
    }

    public StudentProfile get(int index) {
        return records.get(index);
    }

    public int size() {
        return records.size();
    }

    public boolean isEmpty() {
        return records.isEmpty();
    }

    public int countPlaced() {
        int count = 0;
        for (StudentProfile p : records) {
            if (p.isPlaced()) {
                count++;
            }
        }
        return count;
    }
}
