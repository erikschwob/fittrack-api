package de.erikschwob.fittrack.service;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The best estimated one-rep max of one training day, and the set it came from. */
public record OneRepMaxPoint(LocalDate date, BigDecimal estimatedOneRepMax, int reps, BigDecimal weightKg) {
}
