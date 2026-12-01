package pl.workout;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    List<Exercise> findAllByOrderByMuscleGroupAscNameAsc();
}

interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByName(String name);
}

interface TemplateEntryRepository extends JpaRepository<TemplateEntry, Long> {
    List<TemplateEntry> findByUserIdOrderByIdAsc(Long userId);
    List<TemplateEntry> findByUserIdAndDayOrderByIdAsc(Long userId, DayOfWeek day);
    long countByUserIdAndDay(Long userId, DayOfWeek day);
    boolean existsByExerciseId(Long exerciseId);
}

interface WorkoutEntryRepository extends JpaRepository<WorkoutEntry, Long> {
    List<WorkoutEntry> findByUserIdAndWeekStartAndDayOrderByIdAsc(Long userId, LocalDate weekStart, DayOfWeek day);
    long countByUserIdAndWeekStartAndDay(Long userId, LocalDate weekStart, DayOfWeek day);
    long countByUserIdAndWeekStartAndDayAndDoneTrue(Long userId, LocalDate weekStart, DayOfWeek day);
    long countByUserIdAndWeekStart(Long userId, LocalDate weekStart);
    long countByUserIdAndWeekStartAndDoneTrue(Long userId, LocalDate weekStart);
    boolean existsByUserIdAndWeekStartAndTemplateId(Long userId, LocalDate weekStart, Long templateId);
    List<WorkoutEntry> findByUserIdAndWeekStartAndDoneTrue(Long userId, LocalDate weekStart);
    List<WorkoutEntry> findByTemplateId(Long templateId);
    List<WorkoutEntry> findByUserIdAndWeekStartAndTemplateIsNull(Long userId, LocalDate weekStart);
    List<WorkoutEntry> findByUserIsNull();
    List<WorkoutEntry> findByWeekStartIsNull();
    boolean existsByExerciseId(Long exerciseId);
}
