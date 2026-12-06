package com.qianyi.sportstrainingassistant.service;

import com.qianyi.sportstrainingassistant.model.*;
import tools.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.*;

public record AiAdviceReport(String summary, List<Section> sections, List<Volume> volume,
                             LocalDate comparisonDate, String warning) {
    public record Section(String key, String title, List<String> items) {}
    public record Volume(String muscleGroup, Integer previousSets, int proposedSets) {}

    static AiAdviceReport from(JsonNode result, AiTrainingService.Mode mode,
            WeeklyTrainingPlan draft, List<TrainingEntryService.Entry> recentPlans, String warning) {
        LinkedHashMap<String,String> titles = new LinkedHashMap<>();
        switch (mode) {
            case ANALYZE -> {
                titles.put("performance", "训练表现");
                titles.put("issues", "发现的问题");
                titles.put("evidence", "判断依据与数据缺口");
                titles.put("actions", "下一步建议");
            }
            case ADJUST -> {
                titles.put("changes", "主要调整");
                titles.put("reasons", "调整原因");
                titles.put("execution", "执行重点");
            }
            case GENERATE -> {
                titles.put("schedule", "周期安排");
                titles.put("priorities", "训练重点");
                titles.put("reasons", "制定理由");
            }
        }
        titles.put("recovery", "恢复与注意事项");
        String summary = result.path("summary").asString("").strip();
        String legacy = result.path("advice").asString("").strip();
        List<Section> sections = new ArrayList<>();
        JsonNode source = result.path("sections");
        for (var entry : titles.entrySet()) {
            JsonNode values = source.path(entry.getKey());
            List<String> items = new ArrayList<>();
            if (values.isArray()) {
                for (JsonNode item : values) {
                    if (item.isString() && !item.asString().isBlank()) items.add(item.asString().strip());
                }
            }
            if (!items.isEmpty()) sections.add(new Section(entry.getKey(), entry.getValue(), List.copyOf(items)));
        }
        // Preserve readable legacy/provider replies without presenting a fabricated summary.
        if (summary.isBlank()) {
            if (legacy.isBlank()) throw new IllegalArgumentException("Empty AI advice");
            summary = "本次 AI 建议";
        }
        if (sections.isEmpty() && !legacy.isBlank())
            sections.add(new Section("details", "详细建议", List.of(legacy)));
        List<Volume> volume = new ArrayList<>();
        LocalDate comparisonDate = null;
        if (draft != null) {
            Map<String,Integer> proposed = new LinkedHashMap<>();
            for (var day : draft.getDays()) for (var exercise : day.getExercises()) {
                int sets = (int) exercise.getPlannedSets().stream().filter(set -> set.getSetType() == SetType.WORKING).count();
                if (sets > 0) proposed.merge(group(exercise.getMuscleGroup()), sets, Integer::sum);
            }
            Map<String,Integer> previous = new LinkedHashMap<>();
            if (mode == AiTrainingService.Mode.ADJUST) {
                var base = recentPlans.stream().filter(e -> !e.date().isAfter(draft.getStartDate())).findFirst().orElse(null);
                if (base != null && base.data().path("days").isArray()) {
                    comparisonDate = base.date();
                    for (JsonNode day : base.data().path("days")) for (JsonNode ex : day.path("exercises")) {
                        int sets = 0;
                        for (JsonNode set : ex.path("plannedSets")) if ("WORKING".equals(set.path("setType").asString(""))) sets++;
                        if (sets > 0) previous.merge(ex.path("muscleGroup").asString("UNCLASSIFIED"),sets,Integer::sum);
                    }
                }
            }
            Set<String> groups = new LinkedHashSet<>(proposed.keySet());
            groups.addAll(previous.keySet());
            for (String key : groups) volume.add(new Volume(key, comparisonDate == null ? null : previous.getOrDefault(key,0), proposed.getOrDefault(key,0)));
        }
        return new AiAdviceReport(summary,List.copyOf(sections),List.copyOf(volume),comparisonDate,warning);
    }

    private static String group(MuscleGroup muscle) {
        return muscle == null ? "UNCLASSIFIED" : muscle.name();
    }
}
