package pl.workout;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

/**
 * Tworzy wpisy tygodnia z definicji (szablonu). Robi to leniwie: przy pierwszym odczycie tygodnia
 * bieżącego lub przyszłego. Tygodnie przeszłe nie są ruszane, więc stare definicje zostają.
 */
@Service
class PlanService {
    static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    private static final int MAX_WEEKS_AHEAD = 104;

    private final TemplateEntryRepository templates;
    private final WorkoutEntryRepository entries;

    PlanService(TemplateEntryRepository templates, WorkoutEntryRepository entries) {
        this.templates = templates; this.entries = entries;
    }

    static LocalDate monday(LocalDate any) {
        LocalDate d = any != null ? any : LocalDate.now(ZONE);
        return d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static LocalDate currentMonday() { return monday(null); }

    /** synchronized + bez @Transactional: każdy zapis jest osobną transakcją, więc nie powstają duplikaty. */
    synchronized void ensureWeek(AppUser user, LocalDate weekStart) {
        if (weekStart.isBefore(currentMonday()) || weekStart.isAfter(currentMonday().plusWeeks(MAX_WEEKS_AHEAD))) return;
        for (TemplateEntry t : templates.findByUserIdOrderByIdAsc(user.getId())) {
            if (!entries.existsByUserIdAndWeekStartAndTemplateId(user.getId(), weekStart, t.getId())) {
                WorkoutEntry e = new WorkoutEntry(user, weekStart, t.getDay(), t.getExercise(),
                        t.getSets(), t.getReps(), t.getWeightKg());
                e.setTemplate(t);
                entries.save(e);
            }
        }
    }
}
