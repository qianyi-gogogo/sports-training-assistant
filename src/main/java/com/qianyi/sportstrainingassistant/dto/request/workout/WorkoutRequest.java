package com.qianyi.sportstrainingassistant.dto.request.workout;

import com.qianyi.sportstrainingassistant.model.SetType;
import com.qianyi.sportstrainingassistant.model.MuscleGroup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record WorkoutRequest(
        @NotNull LocalDate date,
        @NotNull List<@NotNull @Valid Exercise> completedExercises,
        @Size(max = 4000) String feedbackText) {
    public record Exercise(@NotBlank String exerciseName,
                           @NotEmpty List<@NotNull @Valid Set> completedSets, MuscleGroup muscleGroup) {
        public Exercise(String exerciseName, List<Set> completedSets) { this(exerciseName, completedSets, null); }
    }
    public record Set(@NotNull SetType setType,
                      @NotNull @DecimalMin("-500") @DecimalMax("500") Double weightKg,
                      @NotNull @Min(1) Integer reps,
                      @Min(0) @Max(5) Integer rir) {}
}
