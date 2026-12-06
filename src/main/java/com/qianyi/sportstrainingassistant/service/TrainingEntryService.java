package com.qianyi.sportstrainingassistant.service;

import com.qianyi.sportstrainingassistant.dto.request.plan.WeeklyTrainingPlanRequest;
import com.qianyi.sportstrainingassistant.dto.request.workout.WorkoutRequest;
import com.qianyi.sportstrainingassistant.entity.TrainingEntryEntity;
import com.qianyi.sportstrainingassistant.entity.TrainingEntryEntity.Kind;
import com.qianyi.sportstrainingassistant.model.*;
import com.qianyi.sportstrainingassistant.repository.TrainingEntryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TrainingEntryService {
    private final TrainingEntryRepository repository;
    private final ObjectMapper mapper;
    public TrainingEntryService(TrainingEntryRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }
    public record Entry(Long id, LocalDate date, LocalDateTime createdAt, JsonNode data) {}
    public static WeeklyTrainingPlan toPlan(WeeklyTrainingPlanRequest request) {
        if (request == null || request.getWeekNumber() == null || request.getDays() == null)
            throw new IllegalArgumentException("Missing plan fields");
        return new WeeklyTrainingPlan(request.getWeekNumber(), request.getStartDate(),
                request.getDays().stream().map(day -> {
                    if (day == null || day.getExercises() == null) throw new IllegalArgumentException("Invalid training day");
                    return new TrainingDayPlan(day.getWorkoutName(), day.getDayType(),
                            day.getExercises().stream().map(ex -> {
                                if (ex == null || ex.getSets() == null) throw new IllegalArgumentException("Invalid exercise");
                                return new ExercisePlan(ex.getExerciseName(), ex.getSets().stream().map(set -> {
                                    if (set == null) throw new IllegalArgumentException("Invalid set");
                                    return new PlannedSet(set.getSetType(), set.getWeightKg(), set.getMinReps(), set.getMaxReps());
                                }).toList(), ex.getMuscleGroup());
                            }).toList());
                }).toList());
    }
    public static CompletedWorkout toWorkout(WorkoutRequest request) {
        if (request.completedExercises() == null) throw new IllegalArgumentException("Missing exercises");
        return new CompletedWorkout(request.date(), request.completedExercises().stream().map(ex ->
            new CompletedExercise(ex.exerciseName(), ex.completedSets().stream().map(set ->
                new CompletedSet(set.setType(), set.weightKg(), set.reps(), set.rir())).toList(), ex.muscleGroup())).toList(),
            new DailyTrainingFeedback(request.feedbackText()));
    }
    @Transactional
    public Entry savePlan(Long userId, WeeklyTrainingPlanRequest request) {
        WeeklyTrainingPlan plan = toPlan(request);
        return save(userId, Kind.PLAN, plan.getStartDate(), plan);
    }
    @Transactional
    public Entry saveWorkout(Long userId, WorkoutRequest request) {
        CompletedWorkout workout = toWorkout(request);
        return save(userId, Kind.WORKOUT, workout.getDate(), workout);
    }
    private Entry save(Long userId, Kind kind, LocalDate date, Object value) {
        return response(repository.saveAndFlush(new TrainingEntryEntity(userId, kind, date, mapper.writeValueAsString(value))));
    }
    @Transactional(readOnly = true)
    public List<Entry> history(Long userId, Kind kind, int page) {
        if (page < 0) throw new IllegalArgumentException("Invalid page");
        return repository.findByUserIdAndKindOrderByEntryDateDescIdDesc(userId, kind, PageRequest.of(page, 30))
                .stream().map(this::response).toList();
    }
    @Transactional(readOnly = true)
    public List<Entry> recent(Long userId, Kind kind, LocalDate since) {
        return repository.findByUserIdAndKindAndEntryDateGreaterThanEqualOrderByEntryDateDescIdDesc(userId, kind, since, PageRequest.of(0, 100))
                .stream().map(this::response).toList();
    }
    public long count(Long userId, Kind kind) { return repository.countByUserIdAndKind(userId, kind); }
    private Entry response(TrainingEntryEntity entry) {
        return new Entry(entry.getId(), entry.getEntryDate(), entry.getCreatedAt(), mapper.readTree(entry.getPayload()));
    }
}
