package com.project.riverbed.domain.hand.entitys;

import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.hand.enums.HandRank;
import com.project.riverbed.domain.hand.result.EvaluatedCard;
import com.project.riverbed.domain.round.entitys.Round;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "round_hand_evaluations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_round_hand_evaluation_player",
                        columnNames = {"round_id", "game_id", "player_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoundHandEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false)
    private Round round;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(name = "game_id", referencedColumnName = "game_id"),
            @JoinColumn(name = "player_id", referencedColumnName = "player_id")
    })
    private GamePlayer gamePlayer;

    @Enumerated(EnumType.STRING)
    @Column(name = "hand_rank", nullable = false, length = 30)
    private HandRank handRank;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "best_five_cards", nullable = false, columnDefinition = "jsonb")
    private List<EvaluatedCard> bestFiveCards;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tie_break_values", nullable = false, columnDefinition = "jsonb")
    private List<Integer> tieBreakValues;
}
