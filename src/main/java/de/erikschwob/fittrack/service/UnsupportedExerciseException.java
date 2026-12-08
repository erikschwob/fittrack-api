package de.erikschwob.fittrack.service;

/** Thrown when a statistic is not meaningful for the given exercise. Mapped to HTTP 400. */
public class UnsupportedExerciseException extends RuntimeException {

    public UnsupportedExerciseException(String message) {
        super(message);
    }
}
