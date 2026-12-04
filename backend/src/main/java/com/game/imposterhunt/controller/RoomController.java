package com.game.imposterhunt.controller;

import com.game.imposterhunt.entity.Player;
import com.game.imposterhunt.entity.Room;
import com.game.imposterhunt.repository.PlayerRepository;
import com.game.imposterhunt.repository.RoomRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:4200}")
@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomRepository roomRepository;
    private final PlayerRepository playerRepository;

    public RoomController(
            RoomRepository roomRepository,
            PlayerRepository playerRepository) {

        this.roomRepository = roomRepository;
        this.playerRepository = playerRepository;
    }

    // =========================================================
    // CREATE ROOM
    // =========================================================

    @PostMapping("/create")
    public ResponseEntity<?> createRoom(
            @RequestBody Map<String, String> request) {

        String hostName = request.get("hostName");

        if (hostName == null || hostName.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Host name is required"));
        }

        String roomCode;

        do {
            roomCode = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 6)
                    .toUpperCase();

        } while (roomRepository.existsByRoomCode(roomCode));

        Room room = new Room();

        room.setRoomCode(roomCode);
        room.setHostName(hostName.trim());

        Room savedRoom = roomRepository.save(room);

        // Host is also the first player
        playerRepository.save(
                new Player(hostName.trim(), savedRoom)
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "message", "Room created successfully!",
                        "roomCode", savedRoom.getRoomCode(),
                        "hostName", savedRoom.getHostName(),
                        "status", savedRoom.getStatus()
                )
        );
    }

    // =========================================================
    // JOIN ROOM
    // =========================================================

    @PostMapping("/{roomCode}/join")
    public ResponseEntity<?> joinRoom(
            @PathVariable String roomCode,
            @RequestBody Map<String, String> request) {

        String playerName = request.get("playerName");

        if (playerName == null || playerName.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Player name is required"));
        }

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        if (!"WAITING".equals(room.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "This game has already started"
                    ));
        }

        if (playerRepository.existsByRoom_IdAndPlayerNameIgnoreCase(
                room.getId(),
                playerName.trim())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "This player name is already in the room"
                    ));
        }

        Player player = new Player(
                playerName.trim(),
                room
        );

        playerRepository.save(player);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                Map.of(
                        "message", "Joined room successfully!",
                        "roomCode", room.getRoomCode(),
                        "playerName", player.getPlayerName(),
                        "status", room.getStatus()
                )
        );
    }

    // =========================================================
    // GET PLAYERS
    // =========================================================

    @GetMapping("/{roomCode}/players")
    public ResponseEntity<?> getPlayers(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        List<Map<String, Object>> players =
                playerRepository
                        .findByRoom_Id(room.getId())
                        .stream()
                        .map(player -> {
                            Map<String, Object> playerMap =
                                    new HashMap<>();

                            playerMap.put(
                                    "id",
                                    player.getId()
                            );

                            playerMap.put(
                                    "playerName",
                                    player.getPlayerName()
                            );

                            playerMap.put(
                                    "active",
                                    player.isActive()
                            );

                            return playerMap;
                        })
                        .toList();

        return ResponseEntity.ok(
                Map.of(
                        "roomCode", room.getRoomCode(),
                        "players", players
                )
        );
    }

    // =========================================================
    // GET ROOM STATUS
    // =========================================================

    @GetMapping("/{roomCode}/status")
    public ResponseEntity<?> getRoomStatus(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Room not found"
                    ));
        }

        Map<String, Object> response = new HashMap<>();

        response.put(
                "roomCode",
                room.getRoomCode()
        );

        response.put(
                "status",
                room.getStatus()
        );

        // =====================================================
        // VOTING PROGRESS
        // =====================================================

        if ("VOTING".equals(room.getStatus())) {

            List<Player> activePlayers =
                    playerRepository
                            .findByRoom_IdAndActiveTrue(
                                    room.getId()
                            );

            long votesCast =
                    activePlayers.stream()
                            .filter(player ->
                                    player.getVotedFor() != null)
                            .count();

            response.put(
                    "votesCast",
                    votesCast
            );

            response.put(
                    "totalPlayers",
                    activePlayers.size()
            );

            response.put(
                    "allVotesCast",
                    votesCast == activePlayers.size()
            );
        }

        // =====================================================
        // LAST ELIMINATION INFORMATION
        // =====================================================

        if (room.getLastEliminatedPlayer() != null) {

            response.put(
                    "lastEliminatedPlayer",
                    room.getLastEliminatedPlayer()
            );
        }

        if (room.getLastEliminatedPlayerId() != null) {

            response.put(
                    "lastEliminatedPlayerId",
                    room.getLastEliminatedPlayerId()
            );
        }

        if (room.getLastEliminatedPlayerRole() != null) {

            response.put(
                    "lastEliminatedPlayerRole",
                    room.getLastEliminatedPlayerRole()
            );
        }

        if (room.getLastGameMessage() != null) {

            response.put(
                    "lastGameMessage",
                    room.getLastGameMessage()
            );
        }

        return ResponseEntity.ok(response);
    }

    // =========================================================
    // WORDS
    // =========================================================

    private static final List<String> WORDS = List.of(
            "Pizza",
            "Cricket",
            "Airport",
            "Elephant",
            "Guitar",
            "Mountain",
            "Chocolate",
            "Doctor",
            "Library",
            "Football",
            "Rainbow",
            "Camera"
    );

    // =========================================================
    // HINTS
    // =========================================================

    private static final Map<String, String> HINTS = Map.ofEntries(

            Map.entry("Pizza", "Italian food"),

            Map.entry("Cricket", "Bat and ball"),

            Map.entry("Airport", "Flights and runways"),

            Map.entry(
                    "Elephant",
                    "Large animal with a trunk"
            ),

            Map.entry(
                    "Guitar",
                    "Musical instrument with strings"
            ),

            Map.entry(
                    "Mountain",
                    "High natural landform"
            ),

            Map.entry(
                    "Chocolate",
                    "Sweet treat made from cocoa"
            ),

            Map.entry(
                    "Doctor",
                    "Treats sick people"
            ),

            Map.entry(
                    "Library",
                    "Place full of books"
            ),

            Map.entry(
                    "Football",
                    "Goal and a ball"
            ),

            Map.entry(
                    "Rainbow",
                    "Appears after rain"
            ),

            Map.entry(
                    "Camera",
                    "Used to capture moments"
            )
    );

    // =========================================================
    // START GAME
    // =========================================================

    @PostMapping("/{roomCode}/start")
    public ResponseEntity<?> startGame(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        if (!"WAITING".equals(room.getStatus())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Game has already started"
                    ));
        }

        List<Player> players =
                playerRepository.findByRoom_Id(room.getId());

        if (players.size() < 3) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "At least 3 players are required to start"
                    ));
        }

        String secretWord =
                WORDS.get(
                        ThreadLocalRandom.current()
                                .nextInt(WORDS.size())
                );

        // Exactly ONE imposter
        int imposterIndex =
                ThreadLocalRandom.current()
                        .nextInt(players.size());

        for (int i = 0; i < players.size(); i++) {

            Player player = players.get(i);

            player.setActive(true);
            player.setVotedFor(null);

            if (i == imposterIndex) {

                player.setRole("IMPOSTER");
                player.setAssignedWord(null);

            } else {

                player.setRole("PLAYER");
                player.setAssignedWord(secretWord);
            }

            playerRepository.save(player);
        }

        // Clear any previous result information
        room.setLastEliminatedPlayer(null);
        room.setLastEliminatedPlayerId(null);
        room.setLastEliminatedPlayerRole(null);
        room.setLastGameMessage(null);

        room.setStatus("IN_PROGRESS");

        roomRepository.save(room);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Game started successfully!",

                        "roomCode",
                        room.getRoomCode(),

                        "playerCount",
                        players.size(),

                        "status",
                        room.getStatus()
                )
        );
    }

    // =========================================================
    // START DISCUSSION
    // =========================================================

    @PostMapping("/{roomCode}/discussion")
    public ResponseEntity<?> startDiscussion(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        if (!"IN_PROGRESS".equals(room.getStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Game has not started yet"
                    ));
        }

        room.setStatus("DISCUSSION");

        roomRepository.save(room);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Discussion has started!",

                        "status",
                        room.getStatus()
                )
        );
    }

    // =========================================================
    // START VOTING
    // =========================================================

    @PostMapping("/{roomCode}/voting")
    public ResponseEntity<?> startVoting(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        if (!"DISCUSSION".equals(room.getStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Discussion has not started"
                    ));
        }

        // =====================================================
        // CLEAR OLD VOTES
        // =====================================================

        List<Player> players =
                playerRepository.findByRoom_Id(room.getId());

        for (Player player : players) {

            if (player.isActive()) {

                player.setVotedFor(null);

                playerRepository.save(player);
            }
        }

        // =====================================================
        // CLEAR OLD ELIMINATION RESULT
        // =====================================================

        room.setLastEliminatedPlayer(null);
        room.setLastEliminatedPlayerId(null);
        room.setLastEliminatedPlayerRole(null);
        room.setLastGameMessage(null);

        room.setStatus("VOTING");

        roomRepository.save(room);

        List<Player> activePlayers =
                playerRepository
                        .findByRoom_IdAndActiveTrue(
                                room.getId()
                        );

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Voting has started!",

                        "status",
                        room.getStatus(),

                        "votesCast",
                        0,

                        "totalPlayers",
                        activePlayers.size()
                )
        );
    }

    // =========================================================
    // CAST VOTE
    // =========================================================

    @Transactional
    @PostMapping("/{roomCode}/vote")
    public ResponseEntity<?> castVote(
            @PathVariable String roomCode,
            @RequestBody Map<String, Long> request) {

        Long voterId = request.get("voterId");
        Long targetPlayerId = request.get("targetPlayerId");

        // -----------------------------------------------------
        // Validate request
        // -----------------------------------------------------

        if (voterId == null || targetPlayerId == null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Voter and target player are required"
                    ));
        }

        // -----------------------------------------------------
        // Find room
        // -----------------------------------------------------

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Room not found"
                    ));
        }

        // -----------------------------------------------------
        // Voting must be active
        // -----------------------------------------------------

        if (!"VOTING".equals(room.getStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Voting is not currently active"
                    ));
        }

        // -----------------------------------------------------
        // Find voter
        // -----------------------------------------------------

        Player voter =
                playerRepository.findById(voterId)
                        .orElse(null);

        if (voter == null ||
                !voter.getRoom().getId().equals(room.getId())) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Voter not found in this room"
                    ));
        }

        // -----------------------------------------------------
        // Find target
        // -----------------------------------------------------

        Player target =
                playerRepository.findById(targetPlayerId)
                        .orElse(null);

        if (target == null ||
                !target.getRoom().getId().equals(room.getId())) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Target player not found in this room"
                    ));
        }

        // -----------------------------------------------------
        // Eliminated player cannot vote
        // -----------------------------------------------------

        if (!voter.isActive()) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "Eliminated players cannot vote"
                    ));
        }

        // -----------------------------------------------------
        // Cannot vote for eliminated player
        // -----------------------------------------------------

        if (!target.isActive()) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "This player has already been eliminated"
                    ));
        }

        // -----------------------------------------------------
        // Cannot vote for yourself
        // -----------------------------------------------------

        if (voter.getId().equals(target.getId())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "You cannot vote for yourself"
                    ));
        }

        // -----------------------------------------------------
        // Cannot vote twice
        // -----------------------------------------------------

        if (voter.getVotedFor() != null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "You have already voted"
                    ));
        }

        // =====================================================
        // SAVE VOTE
        // =====================================================

        voter.setVotedFor(target.getId());

        playerRepository.save(voter);

        // =====================================================
        // GET ACTIVE PLAYERS
        // =====================================================

        List<Player> activePlayers =
                playerRepository
                        .findByRoom_IdAndActiveTrue(
                                room.getId()
                        );

        // =====================================================
        // COUNT VOTES
        // =====================================================

        long votesCast =
                activePlayers.stream()
                        .filter(player ->
                                player.getVotedFor() != null)
                        .count();

        // =====================================================
        // NOT EVERYONE HAS VOTED
        // =====================================================

        if (votesCast < activePlayers.size()) {

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Vote recorded successfully!",

                            "voter",
                            voter.getPlayerName(),

                            "votedFor",
                            target.getPlayerName(),

                            "votesCast",
                            votesCast,

                            "totalPlayers",
                            activePlayers.size(),

                            "allVotesCast",
                            false,

                            "status",
                            "VOTING"
                    )
            );
        }

        // =====================================================
        // EVERYONE HAS VOTED
        // =====================================================

        Map<Long, Long> voteCounts =
                activePlayers.stream()
                        .filter(player ->
                                player.getVotedFor() != null)
                        .collect(
                                Collectors.groupingBy(
                                        Player::getVotedFor,
                                        Collectors.counting()
                                )
                        );

        long highestVotes =
                voteCounts.values()
                        .stream()
                        .max(Long::compareTo)
                        .orElse(0L);

        List<Long> highestVotedPlayers =
                voteCounts.entrySet()
                        .stream()
                        .filter(entry ->
                                entry.getValue() == highestVotes)
                        .map(Map.Entry::getKey)
                        .toList();

        // =====================================================
        // TIE
        // =====================================================

        if (highestVotedPlayers.size() > 1) {

            clearVotes(activePlayers);

            room.setLastEliminatedPlayer(null);
            room.setLastEliminatedPlayerId(null);
            room.setLastEliminatedPlayerRole(null);

            room.setLastGameMessage(
                    "Voting ended in a tie. Nobody was eliminated."
            );

            room.setStatus("DISCUSSION");

            roomRepository.save(room);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Voting ended in a tie. Nobody was eliminated.",

                            "result",
                            "TIE",

                            "status",
                            "DISCUSSION"
                    )
            );
        }

        // =====================================================
        // FIND ELIMINATED PLAYER
        // =====================================================

        Long eliminatedPlayerId =
                highestVotedPlayers.get(0);

        Player eliminatedPlayer =
                playerRepository
                        .findById(eliminatedPlayerId)
                        .orElse(null);

        if (eliminatedPlayer == null) {

            return ResponseEntity.status(
                    HttpStatus.INTERNAL_SERVER_ERROR
            ).body(
                    Map.of(
                            "error",
                            "Could not find eliminated player"
                    )
            );
        }

        // =====================================================
        // STORE ELIMINATION INFORMATION BEFORE CHANGING STATE
        // =====================================================

        String eliminatedPlayerName =
                eliminatedPlayer.getPlayerName();

        String eliminatedPlayerRole =
                eliminatedPlayer.getRole();

        Long eliminatedPlayerIdValue =
                eliminatedPlayer.getId();

        // =====================================================
        // ELIMINATE PLAYER
        // =====================================================

        eliminatedPlayer.setActive(false);

        playerRepository.save(eliminatedPlayer);

        // =====================================================
        // CLEAR VOTES
        // =====================================================

        clearVotes(activePlayers);

        // =====================================================
        // SAVE ELIMINATION INFORMATION
        // =====================================================

        room.setLastEliminatedPlayer(
                eliminatedPlayerName
        );

        room.setLastEliminatedPlayerId(
                eliminatedPlayerIdValue
        );

        room.setLastEliminatedPlayerRole(
                eliminatedPlayerRole
        );

        // =====================================================
        // IMPOSTER ELIMINATED
        // =====================================================

        if ("IMPOSTER".equals(eliminatedPlayerRole)) {

            room.setLastGameMessage(
                    eliminatedPlayerName
                            + " was the Imposter! Crew wins!"
            );

            room.setStatus("CREW_WON");

            roomRepository.save(room);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            eliminatedPlayerName
                                    + " was the Imposter! Crew wins!",

                            "result",
                            "CREW_WON",

                            "eliminatedPlayer",
                            eliminatedPlayerName,

                            "eliminatedPlayerId",
                            eliminatedPlayerIdValue,

                            "eliminatedPlayerRole",
                            eliminatedPlayerRole,

                            "status",
                            "CREW_WON"
                    )
            );
        }

        // =====================================================
        // CHECK REMAINING PLAYERS
        // =====================================================

        List<Player> remainingPlayers =
                playerRepository
                        .findByRoom_IdAndActiveTrue(
                                room.getId()
                        );

        long remainingImposters =
                remainingPlayers.stream()
                        .filter(player ->
                                "IMPOSTER".equals(
                                        player.getRole()))
                        .count();

        long remainingCrew =
                remainingPlayers.stream()
                        .filter(player ->
                                "PLAYER".equals(
                                        player.getRole()))
                        .count();

        // =====================================================
        // IMPOSTER WINS
        // =====================================================

        if (remainingImposters >= 1 &&
                remainingCrew <= 1) {

            room.setLastGameMessage(
                    "The Imposter has survived! Imposter wins!"
            );

            room.setStatus("IMPOSTER_WON");

            roomRepository.save(room);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "The Imposter has survived! Imposter wins!",

                            "result",
                            "IMPOSTER_WON",

                            "eliminatedPlayer",
                            eliminatedPlayerName,

                            "eliminatedPlayerId",
                            eliminatedPlayerIdValue,

                            "eliminatedPlayerRole",
                            eliminatedPlayerRole,

                            "status",
                            "IMPOSTER_WON"
                    )
            );
        }

        // =====================================================
        // GAME CONTINUES
        // =====================================================

        room.setLastGameMessage(
                eliminatedPlayerName
                        + " has been eliminated."
        );

        room.setStatus("DISCUSSION");

        roomRepository.save(room);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        eliminatedPlayerName
                                + " has been eliminated.",

                        "result",
                        "PLAYER_ELIMINATED",

                        "eliminatedPlayer",
                        eliminatedPlayerName,

                        "eliminatedPlayerId",
                        eliminatedPlayerIdValue,

                        "eliminatedPlayerRole",
                        eliminatedPlayerRole,

                        "status",
                        "DISCUSSION"
                )
        );
    }

    // =========================================================
    // CLEAR VOTES
    // =========================================================

    private void clearVotes(List<Player> players) {

        for (Player player : players) {

            player.setVotedFor(null);

            playerRepository.save(player);
        }
    }

    // =========================================================
    // GET PLAYER SECRET
    // =========================================================

    @GetMapping("/{roomCode}/players/{playerId}/secret")
    public ResponseEntity<?> getPlayerSecret(
            @PathVariable String roomCode,
            @PathVariable Long playerId) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Room not found"
                    ));
        }

        if (!"IN_PROGRESS".equals(room.getStatus())) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error",
                            "The game has not started"
                    ));
        }

        Player player =
                playerRepository.findById(playerId)
                        .orElse(null);

        if (player == null ||
                !player.getRoom().getId().equals(room.getId())) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error",
                            "Player not found in this room"
                    ));
        }

        String message;
        String word;
        String hint = "";

        // =====================================================
        // IMPOSTER
        // =====================================================

        if ("IMPOSTER".equals(player.getRole())) {

            message =
                    "You are the IMPOSTER! Guess the secret word.";

            word = "";

            String secretWord =
                    playerRepository
                            .findByRoom_Id(room.getId())
                            .stream()
                            .map(Player::getAssignedWord)
                            .filter(assignedWord ->
                                    assignedWord != null)
                            .findFirst()
                            .orElse(null);

            if (secretWord != null) {

                hint =
                        HINTS.getOrDefault(
                                secretWord,
                                "Think of something related to the secret word."
                        );
            }

        } else {

            // =================================================
            // NORMAL PLAYER
            // =================================================

            message =
                    "Keep your secret word hidden from other players.";

            word = player.getAssignedWord();
        }

        return ResponseEntity.ok(
                Map.of(
                        "playerName",
                        player.getPlayerName(),

                        "role",
                        player.getRole(),

                        "word",
                        word,

                        "hint",
                        hint,

                        "message",
                        message
                )
        );
    }

    // =========================================================
    // RESET ROOM (PLAY AGAIN)
    // =========================================================

    @Transactional
    @PostMapping("/{roomCode}/reset")
    public ResponseEntity<?> resetRoom(
            @PathVariable String roomCode) {

        Room room = roomRepository
                .findByRoomCode(roomCode.toUpperCase())
                .orElse(null);

        if (room == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Room not found"));
        }

        List<Player> players =
                playerRepository.findByRoom_Id(room.getId());

        for (Player player : players) {
            player.setActive(true);
            player.setVotedFor(null);
            player.setRole(null);
            player.setAssignedWord(null);
            playerRepository.save(player);
        }

        room.setLastEliminatedPlayer(null);
        room.setLastEliminatedPlayerId(null);
        room.setLastEliminatedPlayerRole(null);
        room.setLastGameMessage(null);
        room.setStatus("WAITING");

        roomRepository.save(room);

        return ResponseEntity.ok(
                Map.of(
                        "message", "Room reset successfully!",
                        "roomCode", room.getRoomCode(),
                        "status", room.getStatus()
                )
        );
    }
}