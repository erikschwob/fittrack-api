package de.erikschwob.fittrack.service;

import de.erikschwob.fittrack.model.Exercise;
import de.erikschwob.fittrack.model.ExerciseCategory;
import de.erikschwob.fittrack.model.WorkoutSet;
import de.erikschwob.fittrack.repository.ExerciseRepository;
import de.erikschwob.fittrack.repository.WorkoutSetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

/**
 * Read-only analytics derived from logged sets: personal records and training
 * volume. The estimated-1RM ranking is computed in Java because the Epley
 * formula is awkward to express portably in JPQL; the volume aggregate is pushed
 * down to SQL.
 */
@Service
@Transactional(readOnly = true)
public class StatsService {

    private static final BinaryOperator<WorkoutSet> BEST_SET =
            BinaryOperator.maxBy(Comparator.comparing(WorkoutSet::estimatedOneRepMax));

    private final WorkoutSetRepository sets;
    private final ExerciseRepository exercises;

    public StatsService(WorkoutSetRepository sets, ExerciseRepository exercises) {
        this.sets = sets;
        this.exercises = exercises;
    }

    /**
     * For every strength exercise that has at least one logged set, the set with
     * the highest estimated one-rep max. Sorted by exercise name for stable output.
     */
    public List<PersonalRecord> personalRecords() {
        List<WorkoutSet> strengthSets = sets.findByCategoryWithExercise(ExerciseCategory.STRENGTH);

        Map<Long, WorkoutSet> bestByExercise = strengthSets.stream()
                .collect(Collectors.toMap(
                        s -> s.getExercise().getId(),
                        s -> s,
                        BEST_SET));

        return bestByExercise.values().stream()
                .map(s -> new PersonalRecord(
                        s.getExercise().getId(),
                        s.getExercise().getName(),
                        s.estimatedOneRepMax(),
                        s.getReps(),
                        s.getWeightKg()))
                .sorted(Comparator.comparing(PersonalRecord::exerciseName))
                .toList();
    }

    /** Best estimated one-rep max per training day for one strength exercise, oldest first. */
    public List<OneRepMaxPoint> progression(Long exerciseId) {
        Exercise exercise = exercises.findById(exerciseId)
                .orElseThrow(() -> new NotFoundException("Exercise " + exerciseId + " not found"));
        if (exercise.getCategory() != ExerciseCategory.STRENGTH) {
            throw new UnsupportedExerciseException(
                    "One-rep max is only defined for strength exercises, not for '" + exercise.getName() + "'");
        }

        Map<LocalDate, WorkoutSet> bestByDay = sets.findByExerciseWithWorkout(exerciseId).stream()
                .collect(Collectors.toMap(
                        s -> s.getWorkout().getPerformedOn(),
                        s -> s,
                        BEST_SET,
                        TreeMap::new));

        return bestByDay.entrySet().stream()
                .map(day -> new OneRepMaxPoint(
                        day.getKey(),
                        day.getValue().estimatedOneRepMax(),
                        day.getValue().getReps(),
                        day.getValue().getWeightKg()))
                .toList();
    }

    /** Training volume per muscle group within an inclusive date range. */
    public List<MuscleVolume> volumeByMuscleGroup(LocalDate from, LocalDate to) {
        return sets.volumeByMuscleGroup(from, to).stream()
                .map(row -> new MuscleVolume(row.getMuscleGroup(), row.getVolume()))
                .toList();
    }
}
