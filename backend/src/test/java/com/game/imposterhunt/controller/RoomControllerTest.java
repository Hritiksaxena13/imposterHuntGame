package com.game.imposterhunt.controller;

import com.game.imposterhunt.entity.Player;
import com.game.imposterhunt.entity.Room;
import com.game.imposterhunt.repository.PlayerRepository;
import com.game.imposterhunt.repository.RoomRepository;
import com.game.imposterhunt.service.WordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RoomControllerTest {

    private MockMvc mockMvc;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private WordService wordService;

    @InjectMocks
    private RoomController roomController;

    private Room room;
    private Player alice;
    private Player bob;
    private Player charlie;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(roomController).build();

        room = new Room();
        ReflectionTestUtils.setField(room, "id", 1L);
        room.setRoomCode("ABC123");
        room.setHostName("Alice");
        room.setStatus("WAITING");

        alice = createPlayer(10L, "Alice", "PLAYER", "Pizza", true);
        bob = createPlayer(20L, "Bob", "PLAYER", "Pizza", true);
        charlie = createPlayer(30L, "Charlie", "IMPOSTER", null, true);
    }

    private Player createPlayer(Long id, String name, String role, String word, boolean active) {
        Player p = new Player(name, room);
        ReflectionTestUtils.setField(p, "id", id);
        p.setRole(role);
        p.setAssignedWord(word);
        p.setActive(active);
        return p;
    }

    @Test
    void createRoom_returnsCreatedRoom() throws Exception {
        when(roomRepository.existsByRoomCode(any())).thenReturn(false);
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        when(playerRepository.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/rooms/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hostName\":\"Alice\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.hostName").value("Alice"))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.roomCode").isNotEmpty());
    }

    @Test
    void startGame_rejectsNonHostWithForbidden() throws Exception {
        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));

        mockMvc.perform(post("/api/rooms/ABC123/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hostName\":\"Bob\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only the host can start the game"));
    }

    @Test
    void startGame_assignsExactlyOneImposter() throws Exception {
        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findByRoom_Id(1L)).thenReturn(List.of(alice, bob, charlie));
        when(wordService.getRandomWord()).thenReturn("Pizza");
        when(playerRepository.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/rooms/ABC123/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"hostName\":\"Alice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        long imposterCount = List.of(alice, bob, charlie).stream()
                .filter(p -> "IMPOSTER".equals(p.getRole()))
                .count();
        assertEquals(1, imposterCount);
    }

    @Test
    void castVote_rejectsSelfVote() throws Exception {
        room.setStatus("VOTING");
        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findById(10L)).thenReturn(Optional.of(alice));

        mockMvc.perform(post("/api/rooms/ABC123/vote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voterId\":10,\"targetPlayerId\":10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("You cannot vote for yourself"));
    }

    @Test
    void castVote_rejectsEliminatedVoter() throws Exception {
        room.setStatus("VOTING");
        bob.setActive(false);
        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findById(20L)).thenReturn(Optional.of(bob));
        when(playerRepository.findById(30L)).thenReturn(Optional.of(charlie));

        mockMvc.perform(post("/api/rooms/ABC123/vote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voterId\":20,\"targetPlayerId\":30}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Eliminated players cannot vote"));
    }

    @Test
    void castVote_eliminatesImposterAndCrewWins() throws Exception {
        room.setStatus("VOTING");
        alice.setVotedFor(30L);
        bob.setVotedFor(30L);

        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findById(30L)).thenReturn(Optional.of(charlie));
        when(playerRepository.findById(10L)).thenReturn(Optional.of(alice));
        when(playerRepository.findByRoom_IdAndActiveTrue(1L)).thenReturn(List.of(alice, bob, charlie));
        when(playerRepository.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/rooms/ABC123/vote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voterId\":30,\"targetPlayerId\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("CREW_WON"))
                .andExpect(jsonPath("$.status").value("CREW_WON"))
                .andExpect(jsonPath("$.eliminatedPlayer").value("Charlie"));

        assertFalse(charlie.isActive());
    }

    @Test
    void castVote_eliminatesCrewLeavingOneCrewAndImposterWins() throws Exception {
        room.setStatus("VOTING");
        alice.setVotedFor(20L);
        charlie.setVotedFor(20L);

        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findById(20L)).thenReturn(Optional.of(bob));
        when(playerRepository.findById(10L)).thenReturn(Optional.of(alice));
        when(playerRepository.findByRoom_IdAndActiveTrue(1L))
                .thenReturn(List.of(alice, bob, charlie))
                .thenReturn(List.of(alice, charlie));
        when(playerRepository.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/rooms/ABC123/vote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voterId\":20,\"targetPlayerId\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("IMPOSTER_WON"))
                .andExpect(jsonPath("$.status").value("IMPOSTER_WON"))
                .andExpect(jsonPath("$.eliminatedPlayer").value("Bob"));

        assertFalse(bob.isActive());
    }

    @Test
    void castVote_tieReturnsToDiscussionWithNoElimination() throws Exception {
        room.setStatus("VOTING");
        Player dave = createPlayer(40L, "Dave", "PLAYER", "Pizza", true);
        alice.setVotedFor(20L);
        bob.setVotedFor(30L);
        charlie.setVotedFor(20L);

        when(roomRepository.findByRoomCode("ABC123")).thenReturn(Optional.of(room));
        when(playerRepository.findById(40L)).thenReturn(Optional.of(dave));
        when(playerRepository.findById(30L)).thenReturn(Optional.of(charlie));
        when(playerRepository.findByRoom_IdAndActiveTrue(1L)).thenReturn(List.of(alice, bob, charlie, dave));
        when(playerRepository.save(any(Player.class))).thenAnswer(inv -> inv.getArgument(0));
        when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/rooms/ABC123/vote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"voterId\":40,\"targetPlayerId\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("TIE"))
                .andExpect(jsonPath("$.status").value("DISCUSSION"));

        assertTrue(bob.isActive());
        assertTrue(charlie.isActive());
        assertNull(alice.getVotedFor());
    }
}
