package pl.workout;

import jakarta.validation.constraints.*;

record DaySummary(String day, String label, long exerciseCount, long doneCount) {}

record EntryResponse(Long id, String day, Long exerciseId, String name, String icon,
                     String muscleGroup, String imageUrl, int sets, int reps, double weightKg, boolean done) {
    static EntryResponse of(WorkoutEntry e) {
        Exercise x = e.getExercise();
        return new EntryResponse(e.getId(), e.getDay().name(), x.getId(), x.getName(), x.getIcon(),
                x.getMuscleGroup(), x.getImageUrl(), e.getSets(), e.getReps(), e.getWeightKg(), e.isDone());
    }

    /** Wpis definicji w tym samym kształcie co wpis tygodnia (done zawsze false). */
    static EntryResponse ofTemplate(TemplateEntry t) {
        Exercise x = t.getExercise();
        return new EntryResponse(t.getId(), t.getDay().name(), x.getId(), x.getName(), x.getIcon(),
                x.getMuscleGroup(), x.getImageUrl(), t.getSets(), t.getReps(), t.getWeightKg(), false);
    }
}

record UpdateEntryRequest(@Min(1) @Max(100) int sets,
                          @Min(1) @Max(1000) int reps,
                          @DecimalMin("0.0") @DecimalMax("1000.0") double weightKg) {}

record DoneRequest(boolean done) {}

/** doneCount = wykonane ćwiczenia, doneSets = suma serii, doneReps = suma powtórzeń (serie × powtórzenia). */
record WeekStat(java.time.LocalDate weekStart, java.time.LocalDate weekEnd, long doneCount, long totalCount,
                long doneSets, long doneReps) {}

record CreateEntryRequest(@NotNull Long exerciseId,
                          @Min(1) @Max(100) int sets,
                          @Min(1) @Max(1000) int reps,
                          @DecimalMin("0.0") @DecimalMax("1000.0") double weightKg) {}
