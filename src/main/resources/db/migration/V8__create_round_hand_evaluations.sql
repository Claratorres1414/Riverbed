CREATE TABLE round_hand_evaluations (
    id UUID PRIMARY KEY,
    round_id UUID NOT NULL,
    game_id UUID NOT NULL,
    player_id UUID NOT NULL,
    hand_rank VARCHAR(30) NOT NULL,
    best_five_cards JSONB NOT NULL,
    tie_break_values JSONB NOT NULL,

    CONSTRAINT uk_round_hand_evaluation_player
        UNIQUE (round_id, game_id, player_id),

    CONSTRAINT fk_round_hand_evaluation_round
        FOREIGN KEY (round_id)
            REFERENCES rounds (id),

    CONSTRAINT fk_round_hand_evaluation_game_player
        FOREIGN KEY (game_id, player_id)
            REFERENCES game_players (game_id, player_id)
);