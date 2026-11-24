package model;

/** Statistics collected during a search. */
public class SearchStats {
    private long filesScanned;
    private long filesMatched;
    private long errors;
    private long timeTaken;

    public synchronized void setFilesScanned(long value) { filesScanned = value; }
    public synchronized void setFilesMatched(long value) { filesMatched = value; }
    public synchronized void setErrors(long value) { errors = value; }
    public synchronized void setTimeTaken(long value) { timeTaken = value; }
    public synchronized long getFilesScanned() { return filesScanned; }
    public synchronized long getFilesMatched() { return filesMatched; }
    public synchronized long getErrors() { return errors; }
    public synchronized long getTimeTaken() { return timeTaken; }

    @Override
    public synchronized String toString() {
        return "\n========== SEARCH STATISTICS =========="
                + "\nFiles Scanned: " + filesScanned
                + "\nFiles Matched: " + filesMatched
                + "\nErrors: " + errors
                + "\nTime Taken: " + timeTaken + " ms"
                + "\n=======================================";
    }
}
