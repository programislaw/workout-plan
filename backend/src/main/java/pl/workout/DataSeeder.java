package pl.workout;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ładuje katalog ćwiczeń (z obrazkami) i użytkowników przy starcie. */
@Component
class DataSeeder implements CommandLineRunner {
    private final ExerciseRepository repo;
    private final AppUserRepository users;
    private final WorkoutEntryRepository entries;
    private final TemplateEntryRepository templates;

    DataSeeder(ExerciseRepository repo, AppUserRepository users, WorkoutEntryRepository entries,
               TemplateEntryRepository templates) {
        this.repo = repo; this.users = users; this.entries = entries; this.templates = templates;
    }

    @Override
    public void run(String... args) throws Exception {
        importImageExercises();
        removeLegacyExercises();
        seedUsers();
    }

    /** Dwóch użytkowników; wpisy sprzed wprowadzenia użytkowników trafiają do Sławka. */
    private void seedUsers() {
        users.findByName("Kasia").orElseGet(() -> users.save(new AppUser("Kasia")));
        AppUser slawek = users.findByName("Sławek").orElseGet(() -> users.save(new AppUser("Sławek")));
        entries.findByUserIsNull().forEach(e -> { e.setUser(slawek); entries.save(e); });
        // wpisy sprzed wprowadzenia tygodni trafiają do bieżącego tygodnia
        LocalDate thisWeek = LocalDate.now(ZoneId.of("Europe/Warsaw")).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        entries.findByWeekStartIsNull().forEach(e -> { e.setWeekStart(thisWeek); entries.save(e); });
        // migracja: dotychczasowy plan bieżącego tygodnia staje się definicją (szablonem) użytkownika
        users.findAll().forEach(u -> entries.findByUserIdAndWeekStartAndTemplateIsNull(u.getId(), thisWeek).forEach(e -> {
            TemplateEntry t = templates.save(new TemplateEntry(u, e.getDay(), e.getExercise(),
                    e.getSets(), e.getReps(), e.getWeightKg()));
            e.setTemplate(t);
            entries.save(e);
        }));
    }

    /** Ćwiczenia z obrazkami (exercise-images/index.json); idempotentne - dodaje tylko brakujące. */
    private void importImageExercises() throws Exception {
        try (var in = new ClassPathResource("exercise-images/index.json").getInputStream()) {
            List<Map<String, String>> items = new ObjectMapper().readValue(in, new TypeReference<>() {});
            Map<String, Exercise> byName = new HashMap<>();
            repo.findAll().forEach(e -> byName.put(e.getName(), e));
            for (var it : items) {
                String url = "/api/images/" + it.get("file");
                Exercise ex = byName.get(it.get("name"));
                if (ex == null) {
                    ex = new Exercise(it.get("name"), it.get("group"), "dumbbell.fill");
                } else if (url.equals(ex.getImageUrl())) {
                    continue;
                }
                ex.setImageUrl(url);
                repo.save(ex);
            }
        }
    }

    /** Dawne ćwiczenia (polskie nazwy i zdjęcia z siłowni), usunięte z katalogu. */
    private static final List<String> LEGACY_NAMES = List.of(
        "Wyciskanie sztangi leżąc",
        "Wyciskanie hantli na ławce skośnej",
        "Rozpiętki z hantlami",
        "Pompki na poręczach",
        "Martwy ciąg",
        "Podciąganie na drążku",
        "Wiosłowanie sztangą",
        "Ściąganie drążka wyciągu górnego",
        "Przysiad ze sztangą",
        "Wypychanie na suwnicy",
        "Wykroki z hantlami",
        "Uginanie nóg leżąc",
        "Prostowanie nóg na maszynie",
        "Wspięcia na palce",
        "Wyciskanie żołnierskie",
        "Unoszenie hantli bokiem",
        "Face pull",
        "Uginanie ramion ze sztangą",
        "Uginanie młotkowe",
        "Wyciskanie francuskie",
        "Prostowanie ramion na wyciągu",
        "Plank",
        "Allahy na wyciągu",
        "Unoszenie nóg w zwisie",
        // zdjęcia ćwiczeń z siłowni (usunięte z katalogu)
        "Ab Crunch Machine",
        "Butterfly",
        "Calf Press",
        "Calf Press On The Leg Press Machine",
        "Decline Smith Press",
        "Dip Machine",
        "Glute Ham Raise",
        "Hack Squat",
        "Leg Extensions",
        "Leg Press",
        "Leverage Chest Press",
        "Leverage Deadlift",
        "Leverage Decline Chest Press",
        "Leverage High Row",
        "Leverage Incline Chest Press",
        "Leverage Iso Row",
        "Leverage Shoulder Press",
        "Leverage Shrug",
        "Lying Leg Curls",
        "Lying Machine Squat",
        "Lying T-Bar Row",
        "Machine Bench Press",
        "Machine Bicep Curl",
        "Machine Preacher Curls",
        "Machine Shoulder (Military) Press",
        "Machine Triceps Extension",
        "Narrow Stance Hack Squats",
        "Narrow Stance Leg Press",
        "Reverse Hyperextension",
        "Reverse Machine Flyes",
        "Seated Calf Raise",
        "Seated Leg Curl",
        "Single-Leg Leg Extension",
        "Smith Machine Behind the Back Shrug",
        "Smith Machine Bench Press",
        "Smith Machine Bent Over Row",
        "Smith Machine Calf Raise",
        "Smith Machine Close-Grip Bench Press",
        "Smith Machine Decline Press",
        "Smith Machine Incline Bench Press",
        "Smith Machine Leg Press",
        "Smith Machine One-Arm Upright Row",
        "Smith Machine Overhead Shoulder Press",
        "Smith Machine Stiff-Legged Deadlift",
        "Smith Machine Upright Row",
        "Smith Single-Leg Split Squat",
        "Standing Calf Raises",
        "Standing Leg Curl",
        "Thigh Abductor",
        "Thigh Adductor"
    );

    /**
     * Kasuje dawne ćwiczenia z katalogu, ale tylko te, których nie używa żaden plan ani tydzień
     * i których nazwy nie ma w aktualnym katalogu (index.json).
     */
    private void removeLegacyExercises() throws Exception {
        java.util.Set<String> current = new java.util.HashSet<>();
        try (var in = new ClassPathResource("exercise-images/index.json").getInputStream()) {
            List<Map<String, String>> items = new ObjectMapper().readValue(in, new TypeReference<>() {});
            items.forEach(it -> current.add(it.get("name")));
        }
        for (Exercise ex : repo.findAll()) {
            if (LEGACY_NAMES.contains(ex.getName()) && !current.contains(ex.getName())
                    && !templates.existsByExerciseId(ex.getId()) && !entries.existsByExerciseId(ex.getId())) {
                repo.delete(ex);
            }
        }
    }
}
