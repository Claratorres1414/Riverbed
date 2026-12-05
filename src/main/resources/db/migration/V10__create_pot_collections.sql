CREATE TABLE pot_contributions (
                                   round_id UUID NOT NULL,
                                   position INTEGER NOT NULL,
                                   player_id UUID NOT NULL,
                                   amount BIGINT NOT NULL,

                                   CONSTRAINT pk_pot_contributions
                                       PRIMARY KEY (round_id, position),

                                   CONSTRAINT fk_pot_contributions_pot
                                       FOREIGN KEY (round_id)
                                           REFERENCES pots (round_id)
                                           ON DELETE CASCADE
);

CREATE TABLE pot_folded_players (
                                    round_id UUID NOT NULL,
                                    player_id UUID NOT NULL,

                                    CONSTRAINT pk_pot_folded_players
                                        PRIMARY KEY (round_id, player_id),

                                    CONSTRAINT fk_pot_folded_players_pot
                                        FOREIGN KEY (round_id)
                                            REFERENCES pots (round_id)
                                            ON DELETE CASCADE
);