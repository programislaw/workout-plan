package pl.workout;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static pl.workout.PlanService.currentMonday;
import static pl.workout.PlanService.monday;

@RestController
@RequestMapping("/api")
public class WorkoutController {
    private static final Locale PL = Locale.forLanguageTag("pl");
    private final ExerciseRepository exercises;
    private final WorkoutEntryRepository entries;
    private final TemplateEntryRepository templates;
    private final AppUserRepository users;
    private final PlanService plan;

    WorkoutController(ExerciseRepository exercises, WorkoutEntryRepository entries,
                      TemplateEntryRepository templates, AppUserRepository users, PlanService plan) {
        this.exercises = exercises; this.entries = entries; this.templates = templates;
        this.users = users; this.plan = plan;
    }

    /** Dla UptimeRobot. Celowo nie dotyka bazy, żeby nie budzić Neona i nie zużywać jego darmowych godzin. */
    @GetMapping("/health")
    java.util.Map<String, String> health() { return java.util.Map.of("status", "UP"); }

    @GetMapping("/users")
    List<AppUser> users() { return users.findAll(); }

    // ---------- WYKONANIE: konkretne tygodnie ----------

    /** Parametr week: dowolna data tygodnia (ISO); bez niego - bieżący tydzień. */
    @GetMapping("/users/{userId}/days")
    List<DaySummary> days(@PathVariable Long userId,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week) {
        AppUser user = requireUser(userId);
        LocalDate ws = monday(week);
        plan.ensureWeek(user, ws);
        return List.of(DayOfWeek.values()).stream()
                .map(d -> new DaySummary(d.name(), label(d), entries.countByUserIdAndWeekStartAndDay(userId, ws, d),
                        entries.countByUserIdAndWeekStartAndDayAndDoneTrue(userId, ws, d))).toList();
    }

    @GetMapping("/users/{userId}/days/{day}/entries")
    List<EntryResponse> dayEntries(@PathVariable Long userId, @PathVariable String day,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week) {
        AppUser user = requireUser(userId);
        LocalDate ws = monday(week);
        plan.ensureWeek(user, ws);
        return entries.findByUserIdAndWeekStartAndDayOrderByIdAsc(userId, ws, parse(day))
                .stream().map(EntryResponse::of).toList();
    }

    /** Zmiana serii/powtórzeń/ciężaru w konkretnym tygodniu (nie zmienia definicji). */
    @PutMapping("/entries/{id}")
    @Transactional
    EntryResponse update(@PathVariable Long id, @Valid @RequestBody UpdateEntryRequest req) {
        WorkoutEntry e = find(id);
        e.update(req.sets(), req.reps(), req.weightKg());
        return EntryResponse.of(e);
    }

    @PatchMapping("/entries/{id}/done")
    @Transactional
    EntryResponse setDone(@PathVariable Long id, @RequestBody DoneRequest req) {
        WorkoutEntry e = find(id);
        e.setDone(req.done());
        return EntryResponse.of(e);
    }

    /** Statystyki: liczba wykonanych ćwiczeń w kolejnych tygodniach, kończąc na tygodniu `to` (domyślnie bieżącym). */
    @GetMapping("/users/{userId}/stats")
    List<WeekStat> stats(@PathVariable Long userId,
                         @RequestParam(defaultValue = "8") int weeks,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        AppUser user = requireUser(userId);
        int n = Math.max(1, Math.min(weeks, 52));
        LocalDate last = monday(to);
        List<WeekStat> result = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            LocalDate ws = last.minusWeeks(i);
            plan.ensureWeek(user, ws);
            List<WorkoutEntry> done = entries.findByUserIdAndWeekStartAndDoneTrue(userId, ws);
            long sets = done.stream().mapToLong(WorkoutEntry::getSets).sum();
            long reps = done.stream().mapToLong(e -> (long) e.getSets() * e.getReps()).sum();
            result.add(new WeekStat(ws, ws.plusDays(6), done.size(),
                    entries.countByUserIdAndWeekStart(userId, ws), sets, reps));
        }
        return result;
    }

    // ---------- DEFINICJA: szablon powtarzany co tydzień ----------

    @GetMapping("/users/{userId}/template/days")
    List<DaySummary> templateDays(@PathVariable Long userId) {
        requireUser(userId);
        return List.of(DayOfWeek.values()).stream()
                .map(d -> new DaySummary(d.name(), label(d), templates.countByUserIdAndDay(userId, d), 0)).toList();
    }

    @GetMapping("/users/{userId}/template/days/{day}/entries")
    List<EntryResponse> templateEntries(@PathVariable Long userId, @PathVariable String day) {
        requireUser(userId);
        return templates.findByUserIdAndDayOrderByIdAsc(userId, parse(day)).stream().map(EntryResponse::ofTemplate).toList();
    }

    /** Dodaje ćwiczenie do dnia tygodnia we wszystkich tygodniach od bieżącego (tygodnie powstają leniwie). */
    @PostMapping("/users/{userId}/template/days/{day}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    EntryResponse addTemplate(@PathVariable Long userId, @PathVariable String day,
                              @Valid @RequestBody CreateEntryRequest req) {
        AppUser user = requireUser(userId);
        DayOfWeek d = parse(day);
        Exercise ex = exercises.findById(req.exerciseId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiego ćwiczenia"));
        return EntryResponse.ofTemplate(templates.save(new TemplateEntry(user, d, ex, req.sets(), req.reps(), req.weightKg())));
    }

    /**
     * Zmienia definicję. Dotyka tylko bieżącego i przyszłych tygodni, i tylko wpisów niewykonanych,
     * których wartości nie zostały ręcznie zmienione względem poprzedniej definicji.
     */
    @PutMapping("/template/entries/{id}")
    @Transactional
    EntryResponse updateTemplate(@PathVariable Long id, @Valid @RequestBody UpdateEntryRequest req) {
        TemplateEntry t = templates.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        int oldSets = t.getSets(), oldReps = t.getReps();
        double oldWeight = t.getWeightKg();
        t.update(req.sets(), req.reps(), req.weightKg());
        for (WorkoutEntry e : entries.findByTemplateId(id)) {
            if (!e.getWeekStart().isBefore(currentMonday()) && !e.isDone()
                    && e.getSets() == oldSets && e.getReps() == oldReps && e.getWeightKg() == oldWeight) {
                e.update(req.sets(), req.reps(), req.weightKg());
            }
        }
        return EntryResponse.ofTemplate(t);
    }

    /**
     * Usuwa z definicji. Z bieżącego i przyszłych tygodni znikają wpisy niewykonane;
     * wpisy wykonane i z tygodni przeszłych zostają (historia).
     */
    @DeleteMapping("/template/entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deleteTemplate(@PathVariable Long id) {
        TemplateEntry t = templates.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        for (WorkoutEntry e : entries.findByTemplateId(id)) {
            if (!e.getWeekStart().isBefore(currentMonday()) && !e.isDone()) entries.delete(e);
            else e.setTemplate(null);
        }
        entries.flush();
        templates.delete(t);
    }

    @GetMapping("/exercises")
    List<Exercise> exercises() { return exercises.findAllByOrderByMuscleGroupAscNameAsc(); }

    private WorkoutEntry find(Long id) {
        return entries.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private AppUser requireUser(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie ma takiego użytkownika"));
    }

    private static DayOfWeek parse(String s) {
        try { return DayOfWeek.valueOf(s.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nieprawidłowy dzień"); }
    }

    private static String label(DayOfWeek d) {
        String s = d.getDisplayName(TextStyle.FULL_STANDALONE, PL);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
