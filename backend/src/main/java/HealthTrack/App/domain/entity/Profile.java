package HealthTrack.App.domain.entity;

import HealthTrack.App.domain.enums.Objective;
import HealthTrack.App.domain.enums.Sex;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "profiles")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = "user")
public class Profile {

    @Id
    @Column(name = "user_id")
    @EqualsAndHashCode.Include
    @Setter(AccessLevel.NONE)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    @Setter(AccessLevel.NONE)
    private User user;

    @Column(name = "birth_date", nullable = false)
    @Setter(AccessLevel.NONE)
    private LocalDate birthDate;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Sex sex;

    @Column(name = "height_cm", nullable = false)
    private int heightCm;

    @Column(name = "updated_at", nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Objective objective;

    public Profile(User user, LocalDate birthDate, Sex sex, int heightCm, Objective objective) {
        this.user = user;
        this.birthDate = birthDate;
        this.sex = sex;
        this.heightCm = heightCm;
        this.objective = objective;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        updatedAt = Instant.now();
    }
}
