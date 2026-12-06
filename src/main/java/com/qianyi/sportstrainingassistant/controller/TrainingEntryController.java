package com.qianyi.sportstrainingassistant.controller;

import com.qianyi.sportstrainingassistant.dto.request.plan.WeeklyTrainingPlanRequest;
import com.qianyi.sportstrainingassistant.dto.request.workout.WorkoutRequest;
import com.qianyi.sportstrainingassistant.entity.TrainingEntryEntity.Kind;
import com.qianyi.sportstrainingassistant.service.TrainingEntryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}")
public class TrainingEntryController {
    private final TrainingEntryService service;
    public TrainingEntryController(TrainingEntryService service) { this.service = service; }
    @PostMapping("/plans") @ResponseStatus(HttpStatus.CREATED)
    public TrainingEntryService.Entry savePlan(@PathVariable Long userId, @Valid @RequestBody WeeklyTrainingPlanRequest request) {
        return service.savePlan(userId, request);
    }
    @GetMapping("/plans")
    public List<TrainingEntryService.Entry> plans(@PathVariable Long userId, @RequestParam(defaultValue = "0") int page) {
        return service.history(userId, Kind.PLAN, page);
    }
    @PostMapping("/workouts") @ResponseStatus(HttpStatus.CREATED)
    public TrainingEntryService.Entry saveWorkout(@PathVariable Long userId, @Valid @RequestBody WorkoutRequest request) {
        return service.saveWorkout(userId, request);
    }
    @GetMapping("/workouts")
    public List<TrainingEntryService.Entry> workouts(@PathVariable Long userId, @RequestParam(defaultValue = "0") int page) {
        return service.history(userId, Kind.WORKOUT, page);
    }
}
