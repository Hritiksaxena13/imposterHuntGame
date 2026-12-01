package com.game.imposterhunt.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "players")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20)
    private String role;

    @Column(length = 100)
    private String assignedWord;

    @Column(nullable = false)
    private String playerName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    private LocalDateTime joinedAt = LocalDateTime.now();

    // True = still playing, False = eliminated
    @Column(nullable = false)
    private boolean active = true;

    // ID of the player this player voted for
    // null = has not voted in the current round
    private Long votedFor;

    public Player() {
    }

    public Player(String playerName, Room room) {
        this.playerName = playerName;
        this.room = room;
    }

    public Long getId() {
        return id;
    }

    public String getPlayerName() {
        return playerName;
    }

    public Room getRoom() {
        return room;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAssignedWord() {
        return assignedWord;
    }

    public void setAssignedWord(String assignedWord) {
        this.assignedWord = assignedWord;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getVotedFor() {
        return votedFor;
    }

    public void setVotedFor(Long votedFor) {
        this.votedFor = votedFor;
    }
}