package com.nnk.chessena.data.socket;

import com.nnk.chessena.engine.Square;

import java.util.List;

/**
 * Các sự kiện nhận từ server Socket.IO (tên event giữ nguyên như bản web: playerColor, startGame,
 * waitingForOpponent, bothPlayersJoined, valid_moves, move_broadcast, promotion_required,
 * promotion_done, invalidMove, game_over, match_result, opponentLeft).
 */
public abstract class OnlineEvent {

    private OnlineEvent() {
    }

    public static final class Connected extends OnlineEvent {
    }

    public static final class ConnectError extends OnlineEvent {
        public final String message;

        public ConnectError(String message) {
            this.message = message;
        }
    }

    public static final class Disconnected extends OnlineEvent {
    }

    public static final class PlayerColor extends OnlineEvent {
        public final char color;

        public PlayerColor(char color) {
            this.color = color;
        }
    }

    public static final class StartGame extends OnlineEvent {
        public final String[][] board;
        public final char turn;

        public StartGame(String[][] board, char turn) {
            this.board = board;
            this.turn = turn;
        }
    }

    public static final class WaitingForOpponent extends OnlineEvent {
    }

    public static final class BothPlayersJoined extends OnlineEvent {
    }

    public static final class ValidMoves extends OnlineEvent {
        public final List<Square> moves;

        public ValidMoves(List<Square> moves) {
            this.moves = moves;
        }
    }

    public static final class MoveBroadcast extends OnlineEvent {
        public final Square from;
        public final Square to;
        public final String captured;
        public final String notation;
        public final String[][] board;
        public final char turn;

        public MoveBroadcast(Square from, Square to, String captured, String notation, String[][] board, char turn) {
            this.from = from;
            this.to = to;
            this.captured = captured;
            this.notation = notation;
            this.board = board;
            this.turn = turn;
        }
    }

    public static final class PromotionRequired extends OnlineEvent {
        public final Square pos;

        public PromotionRequired(Square pos) {
            this.pos = pos;
        }
    }

    public static final class PromotionDone extends OnlineEvent {
        public final String[][] board;
        public final char turn;

        public PromotionDone(String[][] board, char turn) {
            this.board = board;
            this.turn = turn;
        }
    }

    public static final class InvalidMove extends OnlineEvent {
        public final String reason;

        public InvalidMove(String reason) {
            this.reason = reason;
        }
    }

    public static final class GameOverEvent extends OnlineEvent {
        public final String winner;

        public GameOverEvent(String winner) {
            this.winner = winner;
        }
    }

    public static final class MatchResult extends OnlineEvent {
        public final String winnerCode;
        public final String whiteUsername;
        public final String blackUsername;

        public MatchResult(String winnerCode, String whiteUsername, String blackUsername) {
            this.winnerCode = winnerCode;
            this.whiteUsername = whiteUsername;
            this.blackUsername = blackUsername;
        }
    }

    public static final class OpponentLeft extends OnlineEvent {
    }
}
