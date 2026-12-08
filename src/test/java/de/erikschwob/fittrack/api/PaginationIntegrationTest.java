package de.erikschwob.fittrack.api;

import de.erikschwob.fittrack.model.BodyMetric;
import de.erikschwob.fittrack.model.Workout;
import de.erikschwob.fittrack.model.WorkoutSet;
import de.erikschwob.fittrack.repository.BodyMetricRepository;
import de.erikschwob.fittrack.repository.ExerciseRepository;
import de.erikschwob.fittrack.repository.WorkoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Paging, sorting and filtering of the list endpoints, without a surrounding test transaction. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaginationIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    WorkoutRepository workouts;

    @Autowired
    ExerciseRepository exercises;

    @Autowired
    BodyMetricRepository metrics;

    @BeforeEach
    void seed() {
        workouts.deleteAll();
        metrics.deleteAll();
        var bench = exercises.findByNameIgnoreCase("Bench Press").orElseThrow();
        for (int day = 1; day <= 5; day++) {
            LocalDate date = LocalDate.of(2026, 3, day);
            Workout workout = new Workout(date, "Day " + day, null);
            // several sets per workout: a naive join would count rows instead of workouts
            for (int set = 1; set <= 3; set++) {
                workout.addSet(new WorkoutSet(bench, set, 5, new BigDecimal("80.00"), null));
            }
            workouts.save(workout);
            metrics.save(new BodyMetric(date, new BigDecimal("80.0"), null, null));
        }
    }

    @Test
    void pagesWorkoutsNewestFirstWithAllSets() throws Exception {
        mvc.perform(get("/api/workouts").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].title").value("Day 3"))
                .andExpect(jsonPath("$.items[1].title").value("Day 2"))
                .andExpect(jsonPath("$.items[0].sets.length()").value(3))
                .andExpect(jsonPath("$.items[0].sets[0].exerciseName").value("Bench Press"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void pageBeyondTheEndIsEmpty() throws Exception {
        mvc.perform(get("/api/workouts").param("page", "99"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalItems").value(5));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
            "2026-03-04, -, 2",
            "-, 2026-03-02, 2",
            "2026-03-02, 2026-03-04, 3"})
    void filtersWorkoutsByOpenOrClosedDateRange(String from, String to, int expected) throws Exception {
        var request = get("/api/workouts");
        if (from != null) {
            request.param("from", from);
        }
        if (to != null) {
            request.param("to", to);
        }
        mvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(expected));
    }

    @Test
    void pagesBodyMetricsNewestFirst() throws Exception {
        mvc.perform(get("/api/body-metrics").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].measuredOn").value("2026-03-05"))
                .andExpect(jsonPath("$.totalItems").value(5));
    }

    @Test
    void pagesFilteredExercises() throws Exception {
        mvc.perform(get("/api/exercises").param("muscleGroup", "CHEST").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].muscleGroup").value("CHEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "page=1000001", "size=0", "size=101"})
    void rejectsInvalidPagingWithProblemDetail(String query) throws Exception {
        for (String path : new String[]{"/api/workouts", "/api/exercises", "/api/body-metrics"}) {
            mvc.perform(get(path + "?" + query))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType("application/problem+json"));
        }
    }
}
