package dev.fintrack.entries;

// Internal service result; controllers serialize only body, never this wrapper.
public record VersionedRecord<T>(T body, String etag) {
}
