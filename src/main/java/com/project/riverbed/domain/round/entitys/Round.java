package com.project.riverbed.domain.round.entitys;

import com.project.riverbed.domain.game.Game;
import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.round.enums.RoundStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "rounds")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Round {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoundStatus status;

    @Column(name = "cards_distributed", nullable = false)
    @Builder.Default
    private boolean cardsDistributed = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @ManyToMany
    @JoinTable(
            name = "round_winners",
            joinColumns = @JoinColumn(name = "round_id"),
            inverseJoinColumns = {
                    @JoinColumn(name = "game_id"),
                    @JoinColumn(name = "player_id")
            }
    )
    @Builder.Default
    private List<GamePlayer> winners = new ArrayList<>();
}
