import { Component, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { environment } from '../environments/environment';

interface Player {
  id: number;
  playerName: string;
  active: boolean;
}

interface RoomResponse {
  message?: string;
  roomCode: string;
  hostName?: string;
  status?: string;
}

interface SecretResponse {
  playerName: string;
  role: string;
  word?: string;
  category?: string;
  hint?: string;
  message?: string;
}

interface RoomStatusResponse {
  roomCode: string;
  status: string;

  // Voting progress
  votesCast?: number;
  totalPlayers?: number;
  allVotesCast?: boolean;

  // Elimination information
  lastEliminatedPlayer?: string;
  lastEliminatedPlayerId?: number;
  lastEliminatedPlayerRole?: string;
  lastGameMessage?: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnDestroy {

  private apiUrl = environment.apiUrl;

  playerName = '';
  roomCodeInput = '';
  roomCode = '';

  players: Player[] = [];
  currentPlayerId: number | null = null;

  selectedPlayerId: number | null = null;

  hasVoted = false;

  // =========================================================
  // GLOBAL VOTING PROGRESS
  // =========================================================

  votesCast = 0;
  totalVotingPlayers = 0;

  view:
    'home' |
    'room' |
    'game' |
    'discussion' |
    'voting' |
    'eliminated' |
    'local' = 'home';

  playMode: 'online' | 'local' = 'online';
  localPlayerNames: string[] = ['Player 1', 'Player 2', 'Player 3'];
  localPlayers: { name: string; role: 'PLAYER' | 'IMPOSTER'; active: boolean }[] = [];
  localWord = '';
  localCategory = '';
  localHint = '';
  localRevealIndex = 0;
  localPhase: 'handoff' | 'reveal' | 'discussion' | 'voting' | 'gameover' = 'handoff';
  localSelectedIndex: number | null = null;

  private readonly LOCAL_WORDS = [
    { word: 'Pizza', category: 'Food & Drink', hint: 'Oven-baked with toppings' },
    { word: 'Sushi', category: 'Food & Drink', hint: 'Bite-sized with rice' },
    { word: 'Coffee', category: 'Food & Drink', hint: 'Roasted caffeine' },
    { word: 'Airport', category: 'Places', hint: 'Boarding & luggage' },
    { word: 'Library', category: 'Places', hint: 'Shelves & silence' },
    { word: 'Beach', category: 'Places', hint: 'Waves & shoreline' },
    { word: 'Elephant', category: 'Animals', hint: 'Safari giant' },
    { word: 'Penguin', category: 'Animals', hint: 'Flightless swimmer' },
    { word: 'Camera', category: 'Objects', hint: 'Lens & shutter' },
    { word: 'Umbrella', category: 'Objects', hint: 'Folds against rain' },
    { word: 'Guitar', category: 'Music & Sports', hint: 'Plucked strings' },
    { word: 'Cricket', category: 'Music & Sports', hint: 'Wickets & overs' },
    { word: 'Football', category: 'Music & Sports', hint: 'Goals & penalties' },
    { word: 'Doctor', category: 'Professions', hint: 'Clinic & diagnosis' },
    { word: 'Astronaut', category: 'Professions', hint: 'Spacewalk & orbit' },
    { word: 'Mountain', category: 'Nature & Weather', hint: 'Peaks & trails' },
    { word: 'Rainbow', category: 'Nature & Weather', hint: 'Colors after rain' },
    { word: 'Smartphone', category: 'Technology', hint: 'Touchscreen device' },
    { word: 'Wi-Fi', category: 'Technology', hint: 'Wireless signal' }
  ];

  isHost = false;
  loading = false;
  gameOver = false;
  showCelebration = false;
  confettiPieces = Array.from({ length: 24 });

  errorMessage = '';
  successMessage = '';

  private playerPolling:
    ReturnType<typeof setInterval> | null = null;

  private gamePolling:
    ReturnType<typeof setInterval> | null = null;

  gameSecret: SecretResponse | null = null;

  constructor(private http: HttpClient) {}

  // =========================================================
  // CREATE ROOM
  // =========================================================

  createRoom(): void {

    const name = this.playerName.trim();

    if (!name) {
      this.errorMessage =
        'Please enter your player name.';
      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<RoomResponse>(
      `${this.apiUrl}/create`,
      { hostName: name }
    ).subscribe({

      next: (response) => {

        this.roomCode = response.roomCode;
        this.playerName = name;

        this.isHost = true;
        this.view = 'room';

        this.loading = false;

        this.successMessage =
          response.message ||
          'Room created successfully!';

        this.loadPlayers();

        this.startPlayerPolling();
        this.startGamePolling();
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not create the room.'
        );
      }
    });
  }

  // =========================================================
  // JOIN ROOM
  // =========================================================

  joinRoom(): void {

    const name = this.playerName.trim();
    const code =
      this.roomCodeInput.trim().toUpperCase();

    if (!name) {
      this.errorMessage =
        'Please enter your player name.';
      return;
    }

    if (!code) {
      this.errorMessage =
        'Please enter a room code.';
      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<RoomResponse>(
      `${this.apiUrl}/${encodeURIComponent(code)}/join`,
      { playerName: name }
    ).subscribe({

      next: (response) => {

        this.roomCode = response.roomCode;
        this.playerName = name;

        this.isHost = false;
        this.view = 'room';

        this.loading = false;

        this.successMessage =
          response.message ||
          'Joined room successfully!';

        this.loadPlayers();

        this.startPlayerPolling();
        this.startGamePolling();
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not join the room.'
        );
      }
    });
  }

  // =========================================================
  // LOAD PLAYERS
  // =========================================================

  loadPlayers(): void {

    if (!this.roomCode) {
      return;
    }

    this.http.get<{
      roomCode: string;
      players: Player[];
    }>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/players`
    ).subscribe({

      next: (response) => {

        this.players = response.players;

        const currentPlayer =
          this.players.find(
            player =>
              player.playerName.toLowerCase() ===
              this.playerName.trim().toLowerCase()
          );

        this.currentPlayerId =
          currentPlayer?.id ?? null;
      },

      error: (error) => {

        this.handleError(
          error,
          'Could not load the players.'
        );
      }
    });
  }

  // =========================================================
  // PLAYER POLLING
  // =========================================================

  startPlayerPolling(): void {

    this.stopPlayerPolling();

    this.playerPolling =
      setInterval(() => {

        if (
          this.view === 'room' &&
          this.roomCode
        ) {
          this.loadPlayers();
        }

      }, 2000);
  }

  // =========================================================
  // GAME STATUS POLLING
  // =========================================================

  startGamePolling(): void {

    /*
     * Only create ONE polling interval.
     *
     * This is important because repeatedly stopping and
     * starting polling was causing players to get out
     * of sync between Discussion and Voting.
     */
    if (this.gamePolling !== null) {
      return;
    }

    this.gamePolling =
      setInterval(() => {

        if (!this.roomCode) {
          return;
        }

        this.http.get<RoomStatusResponse>(
          `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/status`
        ).subscribe({

          next: (response) => {

            // =================================================
            // GAME OVER
            // =================================================

            if (
              response.status === 'CREW_WON' ||
              response.status === 'IMPOSTER_WON'
            ) {

              this.stopPlayerPolling();

              this.loading = false;

              if (!this.gameOver) {
                this.gameOver = true;
                this.view = 'discussion';
                this.showEliminationMessage(response);
                this.loadPlayers();
              }

              return;
            }

            // =================================================
            // WAITING (ROOM RESET / PLAY AGAIN)
            // =================================================

            if (response.status === 'WAITING' && this.gameOver) {
              this.gameOver = false;
              this.showCelebration = false;
              this.gameSecret = null;
              this.hasVoted = false;
              this.selectedPlayerId = null;
              this.votesCast = 0;
              this.totalVotingPlayers = 0;
              this.view = 'room';
              this.clearMessages();
              this.loadPlayers();
              this.startPlayerPolling();
              return;
            }

            // =================================================
            // DISCUSSION
            // =================================================

            if (response.status === 'DISCUSSION') {

              this.loading = false;

              /*
               * Keep eliminated players on the eliminated screen.
               * Only active players enter discussion.
               */
              if (!this.isCurrentPlayerActive()) {
                this.view = 'eliminated';
              } else if (this.view !== 'discussion') {
                this.view = 'discussion';
              }

              /*
               * A new discussion means the previous vote round
               * has finished.
               */
              this.votesCast = 0;
              this.totalVotingPlayers = 0;

              this.loadPlayers();

              /*
               * Show the elimination/tie message.
               */
              if (response.lastEliminatedPlayer) {

                this.showEliminationMessage(
                  response
                );

              } else if (response.lastGameMessage) {

                this.successMessage =
                  response.lastGameMessage;
              }

              /*
               * DO NOT stop polling here.
               *
               * The host may start voting at any moment,
               * and all other players need to detect it.
               */

              return;
            }

            // =================================================
            // VOTING
            // =================================================

            if (response.status === 'VOTING') {

              this.loading = false;

              /*
               * IMPORTANT:
               * Every player receives the same values from
               * the backend.
               */
              this.votesCast =
                response.votesCast ?? 0;

              this.totalVotingPlayers =
                response.totalPlayers ?? 0;

              /*
               * Keep eliminated players on the eliminated screen.
               * Only active players enter voting.
               */
              if (!this.isCurrentPlayerActive()) {
                this.view = 'eliminated';
              } else if (this.view !== 'voting') {

                this.view = 'voting';

                this.selectedPlayerId = null;
                this.hasVoted = false;

                this.clearMessages();
              }

              this.loadPlayers();

              /*
               * DO NOT stop polling.
               *
               * We need the next vote count to appear
               * automatically for everyone.
               */

              return;
            }

            // =================================================
            // GAME STARTED
            // =================================================

            if (response.status === 'IN_PROGRESS') {

              if (this.view === 'room') {

                this.stopPlayerPolling();

                this.revealSecret();
              }

              return;
            }

          },

          error: (error) => {

            console.error(
              'Could not check game status:',
              error
            );
          }
        });

      }, 2000);
  }

  // =========================================================
  // STOP GAME POLLING
  // =========================================================

  stopGamePolling(): void {

    if (this.gamePolling !== null) {

      clearInterval(this.gamePolling);

      this.gamePolling = null;
    }
  }

  // =========================================================
  // STOP PLAYER POLLING
  // =========================================================

  stopPlayerPolling(): void {

    if (this.playerPolling !== null) {

      clearInterval(this.playerPolling);

      this.playerPolling = null;
    }
  }

  // =========================================================
  // START GAME
  // =========================================================

  startGame(): void {

    if (!this.isHost) {

      this.errorMessage =
        'Only the host can start the game.';

      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<{
      message: string;
      status: string;
    }>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/start`,
      { hostName: this.playerName }
    ).subscribe({

      next: (response) => {

        this.successMessage =
          response.message;

        this.loading = false;

        this.stopPlayerPolling();

        /*
         * Keep game polling alive.
         */
        this.startGamePolling();

        this.revealSecret();
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not start the game.'
        );
      }
    });
  }

  // =========================================================
  // START DISCUSSION
  // =========================================================

  startDiscussion(): void {

    if (!this.isHost) {

      this.errorMessage =
        'Only the host can start the discussion.';

      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<{
      message: string;
      status: string;
    }>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/discussion`,
      { hostName: this.playerName }
    ).subscribe({

      next: (response) => {

        this.loading = false;

        this.view = 'discussion';

        this.stopPlayerPolling();

        this.successMessage =
          response.message;

        /*
         * Keep polling alive.
         */
        this.startGamePolling();
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not start the discussion.'
        );
      }
    });
  }

  // =========================================================
  // START VOTING
  // =========================================================

  startVoting(): void {

    if (!this.isHost) {

      this.errorMessage =
        'Only the host can start voting.';

      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<{
      message: string;
      status: string;
      votesCast?: number;
      totalPlayers?: number;
    }>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/voting`,
      { hostName: this.playerName }
    ).subscribe({

      next: (response) => {

        this.loading = false;

        /*
         * Immediately show voting screen for host.
         */
        this.view = 'voting';

        /*
         * Reset local voting state.
         */
        this.selectedPlayerId = null;
        this.hasVoted = false;

        /*
         * Get initial global voting count.
         */
        this.votesCast =
          response.votesCast ?? 0;

        this.totalVotingPlayers =
          response.totalPlayers ?? 0;

        /*
         * IMPORTANT:
         *
         * We do NOT stop game polling.
         *
         * All other players are already polling the backend.
         * As soon as they see VOTING, they will automatically
         * switch to the voting screen.
         */
        this.startGamePolling();

        this.successMessage =
          response.message;
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not start voting.'
        );
      }
    });
  }

  // =========================================================
  // REVEAL SECRET
  // =========================================================

  revealSecret(): void {

    if (this.currentPlayerId === null) {

      this.loadPlayers();

      this.errorMessage =
        'Player details are loading. Please try again.';

      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.get<SecretResponse>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}` +
      `/players/${this.currentPlayerId}/secret`
    ).subscribe({

      next: (response) => {

        this.gameSecret = response;

        this.view = 'game';

        this.loading = false;

        /*
         * Continue polling so everyone detects
         * Discussion and Voting.
         */
        this.startGamePolling();
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'The game has not started yet. Please wait for the host.'
        );
      }
    });
  }

  // =========================================================
  // CAST VOTE
  // =========================================================

  castVote(): void {

    if (this.currentPlayerId === null) {

      this.errorMessage =
        'Your player details are not loaded yet.';

      return;
    }

    if (this.selectedPlayerId === null) {

      this.errorMessage =
        'Please select a player to vote for.';

      return;
    }

    if (this.hasVoted) {

      this.errorMessage =
        'You have already voted.';

      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<{
      message: string;

      voter?: string;
      votedFor?: string;

      votesCast?: number;
      totalPlayers?: number;
      allVotesCast?: boolean;

      result?: string;

      eliminatedPlayer?: string;
      eliminatedPlayerId?: number;
      eliminatedPlayerRole?: string;

      status?: string;
    }>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/vote`,
      {
        voterId: this.currentPlayerId,
        targetPlayerId: this.selectedPlayerId
      }
    ).subscribe({

      next: (response) => {

        this.loading = false;

        /*
         * The current player has submitted their vote.
         */
        this.hasVoted = true;

        /*
         * Update progress immediately.
         *
         * The backend status polling will continue updating
         * this value for ALL players.
         */
        if (response.votesCast !== undefined) {

          this.votesCast =
            response.votesCast;
        }

        if (response.totalPlayers !== undefined) {

          this.totalVotingPlayers =
            response.totalPlayers;
        }

        // ===================================================
        // ROUND RESULT
        // ===================================================

        if (response.result) {

          /*
           * The backend has already changed the room status.
           *
           * Let the normal status polling handle the screen
           * and personalized message.
           */

          this.loadPlayers();

          return;
        }

        // ===================================================
        // VOTE STILL IN PROGRESS
        // ===================================================

        this.successMessage =
          'Your vote has been submitted.';

        /*
         * DO NOT switch screens.
         *
         * Stay on voting screen and wait for the other
         * players.
         */
      },

      error: (error) => {

        this.loading = false;

        this.handleError(
          error,
          'Could not submit your vote.'
        );
      }
    });
  }

  // =========================================================
  // SHOW PERSONALIZED ELIMINATION MESSAGE
  // =========================================================

  isCurrentPlayerActive(): boolean {
    if (this.currentPlayerId === null) {
      return true;
    }
    const me = this.players.find(
      (p) => p.id === this.currentPlayerId
    );
    return me ? me.active : true;
  }

  private showEliminationMessage(
    response: RoomStatusResponse
  ): void {

    const eliminatedId =
      response.lastEliminatedPlayerId;

    const eliminatedName =
      response.lastEliminatedPlayer;

    const eliminatedRole =
      response.lastEliminatedPlayerRole;

    const isMe =
      eliminatedId !== undefined &&
      this.currentPlayerId !== null &&
      eliminatedId === this.currentPlayerId;

    this.clearMessages();

    // =======================================================
    // IMPOSTER ELIMINATED
    // =======================================================

    if (
      eliminatedRole === 'IMPOSTER' &&
      response.status === 'CREW_WON'
    ) {

      if (isMe) {
        this.errorMessage =
          'You were the Imposter! Crew wins!';
      } else {
        this.successMessage =
          `🎉 ${eliminatedName} was the Imposter! Crew wins!`;
        this.showCelebration = true;
      }

      return;
    }

    // =======================================================
    // IMPOSTER WINS
    // =======================================================

    if (
      response.status === 'IMPOSTER_WON'
    ) {

      const amIImposter =
        this.gameSecret?.role === 'IMPOSTER';

      if (amIImposter) {
        this.successMessage =
          `🎉 You win! You survived as the Imposter! (${eliminatedName} was NOT the Imposter.)`;
        this.showCelebration = true;
      } else if (isMe) {
        this.errorMessage =
          'You have been eliminated. You were NOT the Imposter. The Imposter wins!';
      } else {
        this.errorMessage =
          `❌ ${eliminatedName} was NOT the Imposter. The Imposter wins!`;
      }

      return;
    }

    // =======================================================
    // NORMAL CREW ELIMINATION
    // =======================================================

    if (isMe) {
      this.view = 'eliminated';
      this.errorMessage =
        'You have been eliminated. You were NOT the Imposter.';
    } else if (
      eliminatedName &&
      eliminatedRole === 'PLAYER'
    ) {
      this.errorMessage =
        `❌ ${eliminatedName} was NOT the Imposter.`;
    } else if (response.lastGameMessage) {
      this.successMessage =
        response.lastGameMessage;
    }
  }

  playAgain(): void {
    if (!this.roomCode) {
      return;
    }

    this.clearMessages();
    this.loading = true;

    this.http.post<RoomResponse>(
      `${this.apiUrl}/${encodeURIComponent(this.roomCode)}/reset`,
      { hostName: this.playerName }
    ).subscribe({
      next: () => {
        this.loading = false;
        this.gameOver = false;
        this.showCelebration = false;
        this.gameSecret = null;
        this.hasVoted = false;
        this.selectedPlayerId = null;
        this.votesCast = 0;
        this.totalVotingPlayers = 0;
        this.view = 'room';
        this.loadPlayers();
        this.startPlayerPolling();
        this.startGamePolling();
      },
      error: (error) => {
        this.loading = false;
        this.handleError(error, 'Could not reset the room.');
      }
    });
  }

  // =========================================================
  // COPY ROOM CODE
  // =========================================================

  copyRoomCode(): void {

    navigator.clipboard
      .writeText(this.roomCode)

      .then(() => {

        this.errorMessage = '';

        this.successMessage =
          'Room code copied successfully!';
      })

      .catch(() => {

        this.successMessage =
          'Your room code is: ' +
          this.roomCode;
      });
  }

  // =========================================================
  // BACK TO HOME
  // =========================================================

  backToHome(): void {

    this.stopPlayerPolling();
    this.stopGamePolling();

    this.view = 'home';

    this.playerName = '';
    this.roomCodeInput = '';
    this.roomCode = '';

    this.players = [];

    this.currentPlayerId = null;
    this.selectedPlayerId = null;

    this.hasVoted = false;

    this.votesCast = 0;
    this.totalVotingPlayers = 0;

    this.gameSecret = null;
    this.gameOver = false;
    this.showCelebration = false;

    this.isHost = false;

    this.clearMessages();
  }

  // =========================================================
  // CLEAR MESSAGES
  // =========================================================

  private clearMessages(): void {

    this.errorMessage = '';
    this.successMessage = '';
  }

  // =========================================================
  // HANDLE ERROR
  // =========================================================

  private handleError(
    error: any,
    fallback: string
  ): void {

    this.errorMessage =
      error?.error?.error ||
      error?.error?.message ||
      fallback;
  }

  // =========================================================
  // DESTROY COMPONENT
  // =========================================================

  ngOnDestroy(): void {

    this.stopPlayerPolling();
    this.stopGamePolling();
  }

  // =========================================================
  // PASS & PLAY (SINGLE-DEVICE MODE)
  // =========================================================

  trackByIndex(index: number): number {
    return index;
  }

  addLocalPlayer(): void {
    if (this.localPlayerNames.length >= 12) {
      return;
    }
    this.localPlayerNames.push(`Player ${this.localPlayerNames.length + 1}`);
  }

  removeLocalPlayer(index: number): void {
    if (this.localPlayerNames.length <= 3) {
      return;
    }
    this.localPlayerNames.splice(index, 1);
  }

  startLocalGame(): void {
    const cleaned = this.localPlayerNames
      .map((n) => n.trim())
      .filter((n) => n.length > 0);

    if (cleaned.length < 3) {
      this.errorMessage = 'At least 3 players are required for Pass & Play.';
      return;
    }

    this.clearMessages();
    this.showCelebration = false;

    const pick = this.LOCAL_WORDS[Math.floor(Math.random() * this.LOCAL_WORDS.length)];
    this.localWord = pick.word;
    this.localCategory = pick.category;
    this.localHint = pick.hint;

    const imposterIdx = Math.floor(Math.random() * cleaned.length);
    this.localPlayers = cleaned.map((name, idx) => ({
      name,
      role: idx === imposterIdx ? 'IMPOSTER' : 'PLAYER',
      active: true
    }));

    this.localRevealIndex = 0;
    this.localPhase = 'handoff';
    this.localSelectedIndex = null;
    this.view = 'local';
  }

  revealLocalRole(): void {
    this.localPhase = 'reveal';
  }

  nextLocalPlayer(): void {
    if (this.localRevealIndex + 1 < this.localPlayers.length) {
      this.localRevealIndex++;
      this.localPhase = 'handoff';
    } else {
      this.localPhase = 'discussion';
    }
  }

  startLocalVoting(): void {
    this.clearMessages();
    this.localSelectedIndex = null;
    this.localPhase = 'voting';
  }

  eliminateLocalPlayer(): void {
    if (this.localSelectedIndex === null) {
      return;
    }
    const target = this.localPlayers[this.localSelectedIndex];
    if (!target || !target.active) {
      return;
    }

    target.active = false;
    this.clearMessages();

    if (target.role === 'IMPOSTER') {
      this.successMessage = `🎉 ${target.name} was the Imposter! Crew wins!`;
      this.showCelebration = true;
      this.localPhase = 'gameover';
      return;
    }

    const activeCrew = this.localPlayers.filter((p) => p.active && p.role === 'PLAYER').length;
    const activeImposters = this.localPlayers.filter((p) => p.active && p.role === 'IMPOSTER').length;

    if (activeImposters >= 1 && activeCrew <= 1) {
      this.successMessage = `🎉 Imposter wins! (${target.name} was NOT the Imposter.)`;
      this.showCelebration = true;
      this.localPhase = 'gameover';
      return;
    }

    this.errorMessage = `❌ ${target.name} was NOT the Imposter. Keep discussing!`;
    this.localSelectedIndex = null;
    this.localPhase = 'discussion';
  }

  playAgainLocal(): void {
    this.startLocalGame();
  }

  exitLocalMode(): void {
    this.clearMessages();
    this.showCelebration = false;
    this.view = 'home';
  }
}