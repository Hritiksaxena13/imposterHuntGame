
package com.game.imposterhunt.repository;

import com.game.imposterhunt.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface RoomRepository extends JpaRepository<Room, Long> {
    boolean existsByRoomCode(String roomCode);

    Optional<Room> findByRoomCode(String roomCode);

}