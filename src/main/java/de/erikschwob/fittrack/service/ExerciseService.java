package de.erikschwob.fittrack.service;

import de.erikschwob.fittrack.model.Exercise;
import de.erikschwob.fittrack.model.MuscleGroup;
import de.erikschwob.fittrack.repository.ExerciseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ExerciseService {

    private final ExerciseRepository exercises;

    public ExerciseService(ExerciseRepository exercises) {
        this.exercises = exercises;
    }

    @Transactional(readOnly = true)
    public Page<Exercise> find(MuscleGroup muscleGroup, Pageable paging) {
        return muscleGroup == null ? exercises.findAll(paging) : exercises.findByMuscleGroup(muscleGroup, paging);
    }

    @Transactional(readOnly = true)
    public Exercise get(Long id) {
        return exercises.findById(id)
                .orElseThrow(() -> new NotFoundException("Exercise " + id + " not found"));
    }

    public Exercise create(Exercise exercise) {
        if (exercises.existsByNameIgnoreCase(exercise.getName())) {
            throw new DuplicateException("Exercise '" + exercise.getName() + "' already exists");
        }
        return exercises.save(exercise);
    }
}
