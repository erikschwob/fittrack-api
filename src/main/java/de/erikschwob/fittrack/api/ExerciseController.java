package de.erikschwob.fittrack.api;

import de.erikschwob.fittrack.api.dto.ExerciseDtos.CreateExerciseRequest;
import de.erikschwob.fittrack.api.dto.ExerciseDtos.ExerciseResponse;
import de.erikschwob.fittrack.api.dto.PageResponse;
import de.erikschwob.fittrack.model.MuscleGroup;
import de.erikschwob.fittrack.service.ExerciseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/exercises")
@Tag(name = "Exercises", description = "The exercise catalogue")
public class ExerciseController {

    private final ExerciseService service;

    public ExerciseController(ExerciseService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List exercises", description = "Optionally filtered by muscle group")
    public PageResponse<ExerciseResponse> list(
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        PageRequest paging = PageRequest.of(page, size, Sort.by("id"));
        return PageResponse.from(service.find(muscleGroup, paging), ExerciseResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single exercise by id")
    public ExerciseResponse get(@PathVariable Long id) {
        return ExerciseResponse.from(service.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an exercise")
    public ResponseEntity<ExerciseResponse> create(@Valid @RequestBody CreateExerciseRequest request) {
        ExerciseResponse body = ExerciseResponse.from(service.create(request.toEntity()));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }
}
