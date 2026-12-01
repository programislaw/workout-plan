package pl.workout;

import jakarta.persistence.*;
import java.time.DayOfWeek;

/** Definicja planu: ćwiczenie przypisane do dnia tygodnia, powtarzane w każdym tygodniu od bieżącego w przyszłość. */
@Entity
public class TemplateEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private AppUser user;
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week")
    private DayOfWeek day;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    private Exercise exercise;
    private int sets;
    private int reps;
    private double weightKg;

    protected TemplateEntry() {}
    public TemplateEntry(AppUser user, DayOfWeek day, Exercise exercise, int sets, int reps, double weightKg) {
        this.user = user; this.day = day; this.exercise = exercise;
        this.sets = sets; this.reps = reps; this.weightKg = weightKg;
    }
    public Long getId() { return id; }
    public AppUser getUser() { return user; }
    public DayOfWeek getDay() { return day; }
    public Exercise getExercise() { return exercise; }
    public int getSets() { return sets; }
    public int getReps() { return reps; }
    public double getWeightKg() { return weightKg; }
    public void update(int sets, int reps, double weightKg) {
        this.sets = sets; this.reps = reps; this.weightKg = weightKg;
    }
}
