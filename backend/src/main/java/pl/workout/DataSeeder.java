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

    /** Dawne ćwiczenia z polskimi nazwami (usunięte z katalogu). */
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
        "Unoszenie nóg w zwisie"
    );

    /** Kasuje dawne ćwiczenia z katalogu, ale tylko te, których nie używa żaden plan ani tydzień. */
    private void removeLegacyExercises() {
        for (Exercise ex : repo.findAll()) {
            if (LEGACY_NAMES.contains(ex.getName())
                    && !templates.existsByExerciseId(ex.getId()) && !entries.existsByExerciseId(ex.getId())) {
                repo.delete(ex);
            }
        }
    }
}
