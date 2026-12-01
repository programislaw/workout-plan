package pl.workout;

import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.LocalDate;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"template_id", "week_start"}))
public class WorkoutEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Nullable w schemacie, by ddl-auto=update działało na istniejących danych; DataSeeder przypisuje właściciela. */
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser user;
    /** Definicja, z której powstał wpis (null dla starych tygodni sprzed szablonów). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private TemplateEntry template;
    /** Poniedziałek tygodnia, do którego należy wpis. Nullable w schemacie (migracja); seeder uzupełnia. */
    @Column(name = "week_start")
    private LocalDate weekStart;
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week")
    private DayOfWeek day;
    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    private Exercise exercise;
    private int sets;
    private int reps;
    private double weightKg;
    @Column(nullable = false, columnDefinition = "boolean default false not null")
    private boolean done;

    protected WorkoutEntry() {}
    public WorkoutEntry(AppUser user, LocalDate weekStart, DayOfWeek day, Exercise exercise, int sets, int reps, double weightKg) {
        this.user = user; this.weekStart = weekStart; this.day = day; this.exercise = exercise; this.sets = sets; this.reps = reps; this.weightKg = weightKg;
    }
    public Long getId() { return id; }
    public TemplateEntry getTemplate() { return template; }
    public void setTemplate(TemplateEntry template) { this.template = template; }
    public LocalDate getWeekStart() { return weekStart; }
    public void setWeekStart(LocalDate weekStart) { this.weekStart = weekStart; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public DayOfWeek getDay() { return day; }
    public Exercise getExercise() { return exercise; }
    public int getSets() { return sets; }
    public int getReps() { return reps; }
    public double getWeightKg() { return weightKg; }
    public boolean isDone() { return done; }
    public void setDone(boolean done) { this.done = done; }
    public void update(int sets, int reps, double weightKg) {
        this.sets = sets; this.reps = reps; this.weightKg = weightKg;
    }
}
