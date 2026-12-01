package com.game.imposterhunt.repository;

import com.game.imposterhunt.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    boolean existsByRoom_IdAndPlayerNameIgnoreCase(
            Long roomId, String playerName);

    List<Player> findByRoom_Id(Long roomId);

    List<Player> findByRoom_IdAndActiveTrue(Long roomId);
    
}