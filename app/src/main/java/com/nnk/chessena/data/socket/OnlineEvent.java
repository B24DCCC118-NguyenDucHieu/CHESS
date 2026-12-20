package com.nnk.chessena.data.socket;

import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;

import java.util.List;

/**
 * Các sự kiện nhận từ server Socket.IO (tên event: playerColor, startGame,
 * waitingForOpponent, bothPlayersJoined, valid_moves, move_broadcast, promotion_required,
 * promotion_done, invalidMove, game_over, match_result, opponentLeft) + các event mới:
 * resign, offer_draw / draw_offered, respond_draw / draw_declined, đồng hồ (clock, mili giây),
 * offer_rematch / rematch_offered, respond_rematch / rematch_declined / rematch_unavailable,
 * rejoin_game / resume_game / rejoin_failed, opponent_disconnected / opponent_reconnected.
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
        public final String whiteUsername;
        public final String blackUsername;
        /** Thời gian còn lại (ms); null nếu server không gửi đồng hồ */
        public final Clock clock;

        public BothPlayersJoined(String whiteUsername, String blackUsername, Clock clock) {
            this.whiteUsername = whiteUsername;
            this.blackUsername = blackUsername;
            this.clock = clock;
        }
    }

    /** Thời gian còn lại của 2 bên (mili giây) do server gửi. */
    public static final class Clock {
        public final long whiteMs;
        public final long blackMs;

        public Clock(long whiteMs, long blackMs) {
            this.whiteMs = whiteMs;
            this.blackMs = blackMs;
        }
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
        public final Clock clock;

        public MoveBroadcast(Square from, Square to, String captured, String notation, String[][] board, char turn,
                             Clock clock) {
            this.from = from;
            this.to = to;
            this.captured = captured;
            this.notation = notation;
            this.board = board;
            this.turn = turn;
            this.clock = clock;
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
        public final Clock clock;

        public PromotionDone(String[][] board, char turn, Clock clock) {
            this.board = board;
            this.turn = turn;
            this.clock = clock;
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
        /** checkmate | stalemate | insufficient | fifty | repetition | resign | timeout | abandon | draw */
        public final String reason;

        public GameOverEvent(String winner, String reason) {
            this.winner = winner;
            this.reason = reason;
        }
    }

    public static final class MatchResult extends OnlineEvent {
        public final String winnerCode;
        public final String whiteUsername;
        public final String blackUsername;
        public final String reason;
        /** Server đã lưu kết quả + cập nhật Elo hay chưa */
        public final boolean saved;
        /** Elo trước/sau ván [trước, sau] của từng bên (null nếu server không gửi) */
        public final double[] whiteElo;
        public final double[] blackElo;

        public MatchResult(String winnerCode, String whiteUsername, String blackUsername, String reason,
                           boolean saved, double[] whiteElo, double[] blackElo) {
            this.winnerCode = winnerCode;
            this.whiteUsername = whiteUsername;
            this.blackUsername = blackUsername;
            this.reason = reason;
            this.saved = saved;
            this.whiteElo = whiteElo;
            this.blackElo = blackElo;
        }
    }

    public static final class OpponentLeft extends OnlineEvent {
    }

    /** Đối thủ xin hoà */
    public static final class DrawOffered extends OnlineEvent {
    }

    /** Đối thủ từ chối lời xin hoà của mình */
    public static final class DrawDeclined extends OnlineEvent {
    }

    /** Đối thủ mời đấu lại */
    public static final class RematchOffered extends OnlineEvent {
    }

    /** Đối thủ từ chối đấu lại */
    public static final class RematchDeclined extends OnlineEvent {
    }

    /** Không đấu lại được (đối thủ đã rời phòng) */
    public static final class RematchUnavailable extends OnlineEvent {
    }

    /** Đối thủ mất kết nối, server giữ chỗ trong graceMs */
    public static final class OpponentDisconnected extends OnlineEvent {
        public final long graceMs;

        public OpponentDisconnected(long graceMs) {
            this.graceMs = graceMs;
        }
    }

    /** Đối thủ đã vào lại ván */
    public static final class OpponentReconnected extends OnlineEvent {
    }

    /** Server từ chối yêu cầu vào trận (vd. tự thách đấu chính mình) */
    public static final class JoinError extends OnlineEvent {
        public final String message;

        public JoinError(String message) {
            this.message = message;
        }
    }

    /** Không vào lại được ván cũ (ván đã kết thúc khi mình mất kết nối) */
    public static final class RejoinFailed extends OnlineEvent {
    }

    /** Vào lại ván đang dở: server gửi toàn bộ trạng thái ván */
    public static final class ResumeGame extends OnlineEvent {
        public final char color;
        public final String[][] board;
        public final char turn;
        public final Clock clock;
        public final String whiteUsername;
        public final String blackUsername;
        public final List<MoveRecord> moves;
        public final List<String> whiteLost;
        public final List<String> blackLost;
        public final Move lastMove;

        public ResumeGame(char color, String[][] board, char turn, Clock clock, String whiteUsername,
                          String blackUsername, List<MoveRecord> moves, List<String> whiteLost,
                          List<String> blackLost, Move lastMove) {
            this.color = color;
            this.board = board;
            this.turn = turn;
            this.clock = clock;
            this.whiteUsername = whiteUsername;
            this.blackUsername = blackUsername;
            this.moves = moves;
            this.whiteLost = whiteLost;
            this.blackLost = blackLost;
            this.lastMove = lastMove;
        }
    }
}
