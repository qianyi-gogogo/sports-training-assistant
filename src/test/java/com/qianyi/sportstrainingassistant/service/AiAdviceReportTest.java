package com.qianyi.sportstrainingassistant.service;

import com.qianyi.sportstrainingassistant.model.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AiAdviceReportTest {
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final LocalDate date = LocalDate.of(2026,12,6);

    @Test void analysisUsesOrderedSectionsAndNoInventedVolume() {
        var report = AiAdviceReport.from(mapper.readTree("""
            {"summary":"保持训练","sections":{"actions":["记录数据"],"performance":["表现稳定"],"reasons":["ignore"]}}
            """), AiTrainingService.Mode.ANALYZE, null, List.of(), null);
        assertEquals("保持训练", report.summary());
        assertEquals(List.of("performance","actions"),report.sections().stream().map(AiAdviceReport.Section::key).toList());
        assertTrue(report.volume().isEmpty());
    }

    @Test void legacyReplyRemainsReadable() {
        var report = AiAdviceReport.from(mapper.readTree("{\"advice\":\"旧版建议\"}"),
                AiTrainingService.Mode.ANALYZE,null,List.of(),null);
        assertEquals(List.of("旧版建议"),report.sections().getFirst().items());
    }

    @Test void adjustmentCountsOnlyWorkingSetsAndLabelsBaseline() {
        var day = new TrainingDayPlan("胸",DayType.TRAINING,List.of(new ExercisePlan("卧推",List.of(
                new PlannedSet(SetType.WARM_UP,20d,8,8),
                new PlannedSet(SetType.WORKING,40d,6,8),
                new PlannedSet(SetType.WORKING,40d,6,8)),MuscleGroup.CHEST)));
        var days = new ArrayList<TrainingDayPlan>();
        days.add(day);
        for(int i=1;i<7;i++) days.add(new TrainingDayPlan(null,DayType.REST,List.of()));
        var draft = new WeeklyTrainingPlan(2,date,days);
        var previous = new TrainingEntryService.Entry(1L,date.minusDays(7),LocalDateTime.now(),mapper.readTree("""
            {"days":[{"exercises":[{"muscleGroup":"CHEST","plannedSets":[{"setType":"WORKING"},{"setType":"WARM_UP"}]},{"muscleGroup":"BACK","plannedSets":[{"setType":"WORKING"}]}]}]}
            """));
        var report=AiAdviceReport.from(mapper.readTree("{\"summary\":\"调整\"}"),AiTrainingService.Mode.ADJUST,draft,List.of(previous),null);
        assertEquals(date.minusDays(7),report.comparisonDate());
        assertEquals(List.of(new AiAdviceReport.Volume("CHEST",1,2),new AiAdviceReport.Volume("BACK",1,0)),report.volume());
        var noBaseline=AiAdviceReport.from(mapper.readTree("{\"summary\":\"生成\"}"),AiTrainingService.Mode.GENERATE,draft,List.of(previous),null);
        assertNull(noBaseline.volume().getFirst().previousSets());
        assertNull(noBaseline.comparisonDate());
    }
}
