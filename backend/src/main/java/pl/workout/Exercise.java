package pl.workout;

import jakarta.persistence.*;

@Entity
public class Exercise {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String muscleGroup;
    /** Nazwa symbolu SF Symbols używanego jako ikona w aplikacji iOS. */
    private String icon;
    /** Ścieżka obrazka ćwiczenia (np. /api/images/leg-press-machine.jpg); może być null. */
    private String imageUrl;

    protected Exercise() {}
    public Exercise(String name, String muscleGroup, String icon) {
        this.name = name; this.muscleGroup = muscleGroup; this.icon = icon;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getMuscleGroup() { return muscleGroup; }
    public String getIcon() { return icon; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
