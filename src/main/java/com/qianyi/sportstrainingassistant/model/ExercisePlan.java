package com.qianyi.sportstrainingassistant.model;

import java.util.List;

public class ExercisePlan {

    private final String exerciseName;
    private final MuscleGroup muscleGroup;
    private final List<PlannedSet> plannedSets;


    public ExercisePlan(
            String exerciseName,
            List<PlannedSet> plannedSets) {
        this(exerciseName, plannedSets, null);
    }

    public ExercisePlan(String exerciseName, List<PlannedSet> plannedSets, MuscleGroup muscleGroup) {

        if (exerciseName == null || exerciseName.isBlank()) {
            throw new IllegalArgumentException(
                    "Exercise name cannot be null or blank"
            );
        }

        if (plannedSets == null || plannedSets.isEmpty()) {
            throw new IllegalArgumentException(
                    "Planned sets must contain at least one set"
            );
        }

        for (PlannedSet set : plannedSets) {
            if (set == null) {
                throw new IllegalArgumentException(
                        "Planned sets cannot contain null"
                );
            }
        }

        this.exerciseName = exerciseName.strip();
        this.muscleGroup = muscleGroup;
        this.plannedSets = List.copyOf(plannedSets);
    }


    public MuscleGroup getMuscleGroup() { return muscleGroup; }

    public String getExerciseName() {
        return exerciseName;
    }

    public List<PlannedSet> getPlannedSets() {
        return plannedSets;
    }
}