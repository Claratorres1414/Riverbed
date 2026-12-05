package com.project.riverbed.domain.game.repositorys;

import com.project.riverbed.domain.game.GamePlayer;
import com.project.riverbed.domain.game.GamePlayerId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface GamePlayerRepository extends JpaRepository<GamePlayer, GamePlayerId> {

    @Query("""
        SELECT gp.player.id
        FROM GamePlayer gp
        WHERE gp.game.id = :gameId
        ORDER BY gp.seatNumber ASC
        """)
    List<UUID> findPlayerIdsByGameId(@Param("gameId") UUID gameId);

    List<GamePlayer> findByGameId(UUID gameId);

    List<GamePlayer> findByGameIdOrderBySeatNumberAsc(UUID gameId);

    @Query("SELECT COALESCE(MAX(gp.seatNumber), -1) FROM GamePlayer gp WHERE gp.game.id = :gameId")
    int findMaxSeatNumberByGameId(@Param("gameId") UUID gameId);

    boolean existsByGameIdAndPlayerId(UUID id, UUID playerId);
}
