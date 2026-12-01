package pl.workout;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test")
@AutoConfigureMockMvc
class WorkoutApiTest {
    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired ExerciseRepository exercises;
    @Autowired WorkoutEntryRepository entries;

    private Long userId(String name) throws Exception {
        String json = mvc.perform(get("/api/users")).andReturn().getResponse().getContentAsString();
        return Long.valueOf(json.replaceAll(".*\"id\":(\\d+),\"name\":\"" + name + "\".*", "$1"));
    }

    private String firstId(String json) { return json.replaceAll("^\\[\\{\"id\":(\\d+).*", "$1"); }

    private String body(org.springframework.test.web.servlet.ResultActions a) throws Exception {
        return a.andReturn().getResponse().getContentAsString();
    }

    @Test
    void healthEndpoint() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void usersAreSeeded() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isOk())
           .andExpect(jsonPath("$.length()").value(2))
           .andExpect(jsonPath("$[?(@.name=='Kasia')]").exists())
           .andExpect(jsonPath("$[?(@.name=='Sławek')]").exists());
        mvc.perform(get("/api/users/9999/days")).andExpect(status().isNotFound());
        mvc.perform(get("/api/users/9999/template/days")).andExpect(status().isNotFound());
    }

    @Test
    void templateAppliesFromCurrentWeekOnward() throws Exception {
        Long kasia = userId("Kasia"), slawek = userId("Sławek");
        LocalDate thisWeek = PlanService.currentMonday();
        LocalDate nextWeek = thisWeek.plusWeeks(1), lastWeek = thisWeek.minusWeeks(1);

        // definicja: ćwiczenie w poniedziałek
        mvc.perform(post("/api/users/" + kasia + "/template/days/MONDAY/entries").contentType(MediaType.APPLICATION_JSON)
                .content("{\"exerciseId\":1,\"sets\":4,\"reps\":8,\"weightKg\":80.5}"))
           .andExpect(status().isCreated()).andExpect(jsonPath("$.sets").value(4));
        mvc.perform(get("/api/users/" + kasia + "/template/days")).andExpect(jsonPath("$[0].exerciseCount").value(1));
        // inny użytkownik nie ma definicji
        mvc.perform(get("/api/users/" + slawek + "/template/days")).andExpect(jsonPath("$[0].exerciseCount").value(0));

        // pojawia się w bieżącym i przyszłych tygodniach, ale nie w przeszłym
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + thisWeek)).andExpect(jsonPath("$[0].exerciseCount").value(1));
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + nextWeek.plusWeeks(30))).andExpect(jsonPath("$[0].exerciseCount").value(1));
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + lastWeek)).andExpect(jsonPath("$[0].exerciseCount").value(0));
        mvc.perform(get("/api/users/" + slawek + "/days?week=" + thisWeek)).andExpect(jsonPath("$[0].exerciseCount").value(0));

        // powtórne odczyty nie dublują wpisów
        mvc.perform(get("/api/users/" + kasia + "/days/MONDAY/entries?week=" + thisWeek)).andExpect(jsonPath("$.length()").value(1));

        // wykonanie: zmiana wartości i zaznaczenie w bieżącym tygodniu
        String thisId = firstId(body(mvc.perform(get("/api/users/" + kasia + "/days/MONDAY/entries?week=" + thisWeek))));
        mvc.perform(put("/api/entries/" + thisId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"sets\":5,\"reps\":6,\"weightKg\":42.5}"))
           .andExpect(status().isOk()).andExpect(jsonPath("$.weightKg").value(42.5));
        mvc.perform(patch("/api/entries/" + thisId + "/done").contentType(MediaType.APPLICATION_JSON)
                .content("{\"done\":true}")).andExpect(status().isOk()).andExpect(jsonPath("$.done").value(true));
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + thisWeek)).andExpect(jsonPath("$[0].doneCount").value(1));
        // przyszły tydzień nietknięty
        mvc.perform(get("/api/users/" + kasia + "/days/MONDAY/entries?week=" + nextWeek))
           .andExpect(jsonPath("$[0].sets").value(4)).andExpect(jsonPath("$[0].done").value(false));

        // zmiana definicji: wykonany wpis bieżącego tygodnia zostaje, niewykonany przyszły się zmienia
        String templateId = firstId(body(mvc.perform(get("/api/users/" + kasia + "/template/days/MONDAY/entries"))));
        mvc.perform(put("/api/template/entries/" + templateId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"sets\":6,\"reps\":8,\"weightKg\":90}")).andExpect(status().isOk());
        mvc.perform(get("/api/users/" + kasia + "/days/MONDAY/entries?week=" + thisWeek))
           .andExpect(jsonPath("$[0].sets").value(5)).andExpect(jsonPath("$[0].weightKg").value(42.5));
        mvc.perform(get("/api/users/" + kasia + "/days/MONDAY/entries?week=" + nextWeek))
           .andExpect(jsonPath("$[0].sets").value(6)).andExpect(jsonPath("$[0].weightKg").value(90.0));

        // usunięcie z definicji: wykonany wpis (historia) zostaje, przyszłe znikają
        mvc.perform(delete("/api/template/entries/" + templateId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/users/" + kasia + "/template/days")).andExpect(jsonPath("$[0].exerciseCount").value(0));
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + thisWeek)).andExpect(jsonPath("$[0].exerciseCount").value(1));
        mvc.perform(get("/api/users/" + kasia + "/days?week=" + nextWeek)).andExpect(jsonPath("$[0].exerciseCount").value(0));
    }

    @Test
    void statsCountDoneExercisesPerWeek() throws Exception {
        AppUser slawek = users.findByName("Sławek").orElseThrow();
        Exercise ex = exercises.findAll().get(0);
        LocalDate week = LocalDate.of(2025, 3, 3);
        WorkoutEntry done = new WorkoutEntry(slawek, week, java.time.DayOfWeek.WEDNESDAY, ex, 3, 10, 15);
        done.setDone(true);
        entries.save(done);
        entries.save(new WorkoutEntry(slawek, week, java.time.DayOfWeek.FRIDAY, ex, 3, 10, 15));

        // 5.03.2025 (środa) należy do tygodnia od poniedziałku 3.03
        mvc.perform(get("/api/users/" + slawek.getId() + "/stats?weeks=2&to=2025-03-05")).andExpect(status().isOk())
           .andExpect(jsonPath("$.length()").value(2))
           .andExpect(jsonPath("$[0].weekStart").value("2025-02-24"))
           .andExpect(jsonPath("$[0].doneCount").value(0))
           .andExpect(jsonPath("$[1].weekStart").value("2025-03-03"))
           .andExpect(jsonPath("$[1].weekEnd").value("2025-03-09"))
           .andExpect(jsonPath("$[1].doneCount").value(1))
           .andExpect(jsonPath("$[1].totalCount").value(2))
           .andExpect(jsonPath("$[1].doneSets").value(3))     // tylko wykonany wpis: 3 serie
           .andExpect(jsonPath("$[1].doneReps").value(30))    // 3 × 10
           .andExpect(jsonPath("$[0].doneSets").value(0));
        // tydzień przeszły nie dostaje wpisów z definicji
        mvc.perform(get("/api/users/" + slawek.getId() + "/days?week=2025-03-03")).andExpect(jsonPath("$[2].exerciseCount").value(1));
    }

    @Test
    void imageExercisesAreImported() throws Exception {
        mvc.perform(get("/api/exercises"))
           .andExpect(jsonPath("$[?(@.name=='Leg Press Machine')].imageUrl").value("/api/images/leg-press-machine.jpg"))
           .andExpect(jsonPath("$[?(@.name=='Bench Row')].muscleGroup").value("Dumbbell Bench"));
        mvc.perform(get("/api/exercises")).andExpect(jsonPath("$.length()").value(65))
           .andExpect(jsonPath("$[?(@.name=='Machine Bench Press')]").isEmpty())
           .andExpect(jsonPath("$[?(@.name=='Seated Row')].muscleGroup").value("Full Body Workout"))
           .andExpect(jsonPath("$[?(@.name=='DB Deadlift')].muscleGroup").value("DB Bench Workout"))
           .andExpect(jsonPath("$[?(@.name=='Smith Machine Squat')].muscleGroup").value("Leg Day"))
           .andExpect(jsonPath("$[?(@.name=='Prostowanie nóg na maszynie')]").isEmpty());
        mvc.perform(get("/api/images/leg-press-machine.jpg")).andExpect(status().isOk())
           .andExpect(content().contentTypeCompatibleWith("image/jpeg"));
    }

    @Test
    void validation() throws Exception {
        Long kasia = userId("Kasia");
        mvc.perform(post("/api/users/" + kasia + "/template/days/MONDAY/entries").contentType(MediaType.APPLICATION_JSON)
                .content("{\"exerciseId\":1,\"sets\":0,\"reps\":8,\"weightKg\":10}"))
           .andExpect(status().isBadRequest());
        mvc.perform(get("/api/users/" + kasia + "/days/FOO/entries")).andExpect(status().isBadRequest());
        mvc.perform(put("/api/entries/999999").contentType(MediaType.APPLICATION_JSON)
                .content("{\"sets\":1,\"reps\":1,\"weightKg\":1}")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/template/entries/999999")).andExpect(status().isNotFound());
    }
}
