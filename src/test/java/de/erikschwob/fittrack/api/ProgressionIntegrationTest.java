package de.erikschwob.fittrack.api;

import de.erikschwob.fittrack.model.Exercise;
import de.erikschwob.fittrack.model.ExerciseCategory;
import de.erikschwob.fittrack.model.MuscleGroup;
import de.erikschwob.fittrack.model.Workout;
import de.erikschwob.fittrack.model.WorkoutSet;
import de.erikschwob.fittrack.repository.ExerciseRepository;
import de.erikschwob.fittrack.repository.WorkoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProgressionIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    WorkoutRepository workouts;

    @Autowired
    ExerciseRepository exercises;

    Exercise squat;

    @BeforeEach
    void createExercise() {
        squat = newExercise("Progression Squat", ExerciseCategory.STRENGTH);
    }

    @Test
    void returnsBestSetPerDayInChronologicalOrder() throws Exception {
        Exercise other = newExercise("Progression Press", ExerciseCategory.STRENGTH);
        log("2026-02-08", set(squat, 5, "110"));
        log("2026-02-01", set(squat, 10, "90"), set(squat, 3, "120"), set(other, 5, "200"));
        // second session on the same day: both belong to one data point
        log("2026-02-08", set(squat, 5, "100"));

        progression(squat.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].date").value("2026-02-01"))
                .andExpect(jsonPath("$[0].estimatedOneRepMax").value(132.00))
                .andExpect(jsonPath("$[0].reps").value(3))
                .andExpect(jsonPath("$[0].weightKg").value(120))
                .andExpect(jsonPath("$[1].date").value("2026-02-08"))
                .andExpect(jsonPath("$[1].estimatedOneRepMax").value(128.33));
    }

    @Test
    void isEmptyForAnExerciseWithoutSets() throws Exception {
        progression(squat.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void returns404ForUnknownExercise() throws Exception {
        progression(999999L).andExpect(status().isNotFound());
    }

    @Test
    void rejectsNonStrengthExerciseWith400() throws Exception {
        ExerciseCategory category = Arrays.stream(ExerciseCategory.values())
                .filter(c -> c != ExerciseCategory.STRENGTH).findFirst().orElseThrow();

        progression(newExercise("Progression Other", category).getId())
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/problem+json"));
    }

    private ResultActions progression(Long exerciseId) throws Exception {
        return mvc.perform(get("/api/stats/progression").param("exerciseId", exerciseId.toString()));
    }

    private Exercise newExercise(String name, ExerciseCategory category) {
        return exercises.save(new Exercise(name, MuscleGroup.LEGS, category, null));
    }

    private WorkoutSet set(Exercise exercise, int reps, String weightKg) {
        return new WorkoutSet(exercise, 1, reps, new BigDecimal(weightKg), null);
    }

    private void log(String date, WorkoutSet... sets) {
        Workout workout = new Workout(LocalDate.parse(date), "Test session", null);
        Arrays.stream(sets).forEach(workout::addSet);
        workouts.saveAndFlush(workout);
    }
}
