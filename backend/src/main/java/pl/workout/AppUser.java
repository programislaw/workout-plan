package pl.workout;

import jakarta.persistence.*;

/** Użytkownik aplikacji (tabela app_user, bo "user" jest słowem zastrzeżonym w Postgresie). */
@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String name;

    protected AppUser() {}
    public AppUser(String name) { this.name = name; }
    public Long getId() { return id; }
    public String getName() { return name; }
}
