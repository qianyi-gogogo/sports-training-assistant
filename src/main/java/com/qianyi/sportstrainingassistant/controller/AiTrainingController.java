package com.qianyi.sportstrainingassistant.controller;

import com.qianyi.sportstrainingassistant.service.AiTrainingService;
import com.qianyi.sportstrainingassistant.service.ChatGptLocalService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/users/{userId}/ai")
public class AiTrainingController {
    private final AiTrainingService service;
    private final ChatGptLocalService local;
    public AiTrainingController(AiTrainingService service, ChatGptLocalService local) { this.service = service; this.local = local; }
    public record Request(@NotNull AiTrainingService.Mode mode, @Size(max=4000) String notes, @NotNull LocalDate startDate, AiTrainingService.Provider provider) {}
    @GetMapping("/status")
    public Map<String, Object> status(@PathVariable Long userId) { return Map.of("configured", service.configured(), "chatgpt", local.status(userId)); }
    @PostMapping("/chatgpt/connect")
    public ChatGptLocalService.Status connect(@PathVariable Long userId) { return local.connect(userId); }
    @PostMapping("/chatgpt/disconnect")
    public ChatGptLocalService.Status disconnect(@PathVariable Long userId) { return local.disconnect(userId); }
    @PostMapping("/advice")
    public AiTrainingService.Result advice(@PathVariable Long userId, @Valid @RequestBody Request request) {
        return service.advise(userId, request.mode(), request.notes(), request.startDate(), request.provider());
    }
}
