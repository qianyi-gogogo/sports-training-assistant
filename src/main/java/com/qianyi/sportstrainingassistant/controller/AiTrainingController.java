package com.qianyi.sportstrainingassistant.controller;

import com.qianyi.sportstrainingassistant.service.AiTrainingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/users/{userId}/ai")
public class AiTrainingController {
    private final AiTrainingService service;
    public AiTrainingController(AiTrainingService service) { this.service = service; }
    public record Request(@NotNull AiTrainingService.Mode mode, @Size(max=4000) String notes, @NotNull LocalDate startDate) {}
    @GetMapping("/status")
    public Map<String, Boolean> status(@PathVariable Long userId) { return Map.of("configured", service.configured()); }
    @PostMapping("/advice")
    public AiTrainingService.Result advice(@PathVariable Long userId, @Valid @RequestBody Request request) {
        return service.advise(userId, request.mode(), request.notes(), request.startDate());
    }
}
