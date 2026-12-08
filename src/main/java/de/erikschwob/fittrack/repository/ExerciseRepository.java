package de.erikschwob.fittrack.repository;

import de.erikschwob.fittrack.model.Exercise;
import de.erikschwob.fittrack.model.MuscleGroup;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    Page<Exercise> findByMuscleGroup(MuscleGroup muscleGroup, Pageable paging);

    Optional<Exercise> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
