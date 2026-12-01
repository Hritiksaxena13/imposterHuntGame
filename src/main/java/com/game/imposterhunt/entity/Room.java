
package com.game.imposterhunt.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rooms")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 6)
    private String roomCode;

    @Column(nullable = false)
    private String hostName;

    @Column(nullable = false)
    private String status = "WAITING";

    private LocalDateTime createdAt = LocalDateTime.now();

    // Stores the result of the latest voting round
private String lastEliminatedPlayer;

private String lastGameMessage;

private Long lastEliminatedPlayerId;

private String lastEliminatedPlayerRole;

    public Room() {
    }

    public Long getId() {
        return id;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public void setRoomCode(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getHostName() {
        return hostName;
    }

    public void setHostName(String hostName) {
        this.hostName = hostName;
    }


    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }


    public String getLastEliminatedPlayer() {
    return lastEliminatedPlayer;
}

public void setLastEliminatedPlayer(String lastEliminatedPlayer) {
    this.lastEliminatedPlayer = lastEliminatedPlayer;
}

public String getLastGameMessage() {
    return lastGameMessage;
}

public void setLastGameMessage(String lastGameMessage) {
    this.lastGameMessage = lastGameMessage;
}


public Long getLastEliminatedPlayerId() {
    return lastEliminatedPlayerId;
}

public void setLastEliminatedPlayerId(Long lastEliminatedPlayerId) {
    this.lastEliminatedPlayerId = lastEliminatedPlayerId;
}

public String getLastEliminatedPlayerRole() {
    return lastEliminatedPlayerRole;
}

public void setLastEliminatedPlayerRole(String lastEliminatedPlayerRole) {
    this.lastEliminatedPlayerRole = lastEliminatedPlayerRole;
}
}