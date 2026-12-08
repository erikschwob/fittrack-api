package de.erikschwob.fittrack.repository;

import de.erikschwob.fittrack.model.Workout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkoutRepository extends JpaRepository<Workout, Long>, JpaSpecificationExecutor<Workout> {

    /**
     * Loads a workout together with its sets and their exercises in one query.
     * Used by the read endpoints so the response can be serialized after the
     * transaction closes ({@code open-in-view} is disabled) without lazy-loading.
     */
    @Query("""
            select distinct w from Workout w
            left join fetch w.sets s
            left join fetch s.exercise
            where w.id = :id
            """)
    Optional<Workout> findByIdWithSets(@Param("id") Long id);

    /**
     * Fetches the sets for one page of workouts. Kept separate from the paged query
     * because SQL limits apply to joined rows, not to workouts.
     */
    @Query("""
            select distinct w from Workout w
            left join fetch w.sets s
            left join fetch s.exercise
            where w in :workouts
            """)
    List<Workout> fetchSets(@Param("workouts") List<Workout> workouts);
}
