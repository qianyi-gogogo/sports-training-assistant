package com.qianyi.sportstrainingassistant.service;

import com.qianyi.sportstrainingassistant.dto.request.plan.*;
import com.qianyi.sportstrainingassistant.dto.request.workout.WorkoutRequest;
import com.qianyi.sportstrainingassistant.model.*;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TrainingEntryServiceTest {
    @Test void acceptsSevenRestDays() {
        var day = new TrainingDayPlanRequest();
        day.setDayType(DayType.REST); day.setExercises(List.of());
        var plan = new WeeklyTrainingPlanRequest();
        plan.setWeekNumber(1); plan.setStartDate(LocalDate.of(2026, 12, 7));
        plan.setDays(Collections.nCopies(7, day));
        assertEquals(7, TrainingEntryService.toPlan(plan).getDays().size());
        plan.setDays(List.of(day));
        assertThrows(IllegalArgumentException.class, () -> TrainingEntryService.toPlan(plan));
    }
    @Test void preservesWorkoutSetsAndFeedback() {
        var set = new WorkoutRequest.Set(SetType.WORKING, 60d, 8, 2);
        var request = new WorkoutRequest(LocalDate.of(2026,12,6), List.of(new WorkoutRequest.Exercise("Bench", List.of(set))), "Good");
        var workout = TrainingEntryService.toWorkout(request);
        assertEquals(60d, workout.getCompletedExercises().getFirst().getCompletedSets().getFirst().getWeightKg());
        assertEquals("Good", workout.getFeedback().getFeedbackText());
    }
}
