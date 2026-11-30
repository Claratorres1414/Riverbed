CREATE TABLE round_winners (
    round_id UUID NOT NULL,
    game_id UUID NOT NULL,
    player_id UUID NOT NULL,

    CONSTRAINT pk_round_winners
       PRIMARY KEY (round_id, player_id),

    CONSTRAINT fk_round_winners_round
       FOREIGN KEY (round_id)
           REFERENCES rounds(id),

    CONSTRAINT fk_round_winners_game_player
       FOREIGN KEY (game_id, player_id)
           REFERENCES game_players(game_id, player_id)
);