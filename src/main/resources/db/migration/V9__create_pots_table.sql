CREATE TABLE pots (
    round_id UUID PRIMARY KEY,
    total BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,

    CONSTRAINT fk_pot_round
      FOREIGN KEY (round_id)
          REFERENCES rounds(id)
);