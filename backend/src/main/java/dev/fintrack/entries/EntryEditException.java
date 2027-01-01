package dev.fintrack.entries;

public class EntryEditException extends RuntimeException {
    private final int status;

    public EntryEditException(int status) {
        this.status = status;
    }

    public int status() {
        return status;
    }
}
