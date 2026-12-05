-- Assentos fixos por partida e posição do Dealer.
ALTER TABLE game_players ADD COLUMN seat_number INTEGER;

-- Preserva a ordem de entrada dos jogadores já cadastrados.
WITH ordered_players AS (
    SELECT game_id, player_id,
           ROW_NUMBER() OVER (PARTITION BY game_id ORDER BY joined_at ASC, player_id ASC) - 1 AS seat
    FROM game_players
)
UPDATE game_players gp
SET seat_number = ordered_players.seat
FROM ordered_players
WHERE gp.game_id = ordered_players.game_id
  AND gp.player_id = ordered_players.player_id;

ALTER TABLE game_players ALTER COLUMN seat_number SET NOT NULL;
ALTER TABLE game_players ADD CONSTRAINT chk_game_players_seat_number CHECK (seat_number >= 0);
CREATE UNIQUE INDEX uk_game_players_game_seat ON game_players(game_id, seat_number);

ALTER TABLE games ADD COLUMN dealer_seat INTEGER;
ALTER TABLE games ADD CONSTRAINT chk_games_dealer_seat CHECK (dealer_seat IS NULL OR dealer_seat >= 0);
