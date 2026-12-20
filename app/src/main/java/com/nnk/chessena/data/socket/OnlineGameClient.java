package com.nnk.chessena.data.socket;

import com.nnk.chessena.R;
import com.nnk.chessena.ChessenaApp;
import android.os.Handler;
import android.os.Looper;

import com.nnk.chessena.BuildConfig;
import com.nnk.chessena.engine.Move;
import com.nnk.chessena.engine.MoveRecord;
import com.nnk.chessena.engine.Square;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.socket.client.IO;
import io.socket.client.Socket;

/**
 * Client Socket.IO nói chuyện với socket server (cổng 3001).
 * Tên event: joinGame, get_valid_moves, req_move, promote,
 * playerColor, startGame, waitingForOpponent, bothPlayersJoined, valid_moves,
 * move_broadcast, promotion_required, promotion_done, invalidMove, game_over, match_result, opponentLeft.
 * Sự kiện được chuyển về luồng chính trước khi gọi [Listener].
 */
public class OnlineGameClient {

    public interface Listener {
        void onEvent(OnlineEvent event);
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Socket socket;
    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void connect(String token) {
        disconnect();
        IO.Options opts = new IO.Options();
        opts.auth = Collections.singletonMap("token", token);
        opts.reconnection = true;
        opts.forceNew = true;
        // server miễn phí (Render) đang ngủ cần tới ~1 phút để dậy
        opts.timeout = 75_000;
        Socket s;
        try {
            s = IO.socket(BuildConfig.SOCKET_URL, opts);
        } catch (URISyntaxException e) {
            emit(new OnlineEvent.ConnectError(ChessenaApp.text(R.string.error_bad_server_url)));
            return;
        }
        socket = s;

        s.on(Socket.EVENT_CONNECT, args -> emit(new OnlineEvent.Connected()));
        s.on(Socket.EVENT_CONNECT_ERROR, args -> {
            Object a = args.length > 0 ? args[0] : null;
            String msg = null;
            if (a instanceof Exception) msg = ((Exception) a).getMessage();
            if (msg == null && a instanceof JSONObject) msg = ((JSONObject) a).optString("message");
            if (msg == null && a != null) msg = a.toString();
            emit(new OnlineEvent.ConnectError(connectErrorMessage(msg)));
        });
        s.on(Socket.EVENT_DISCONNECT, args -> emit(new OnlineEvent.Disconnected()));

        s.on("playerColor", args -> {
            if (args.length == 0 || args[0] == null) return;
            String c = args[0].toString();
            if (c.isEmpty()) return;
            emit(new OnlineEvent.PlayerColor(c.charAt(0)));
        });
        s.on("startGame", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            try {
                emit(new OnlineEvent.StartGame(toBoard(o.getJSONArray("board")), turnOf(o)));
            } catch (JSONException ignored) {
                // gói tin sai định dạng – bỏ qua như bản Kotlin cũ
            }
        });
        s.on("waitingForOpponent", args -> emit(new OnlineEvent.WaitingForOpponent()));
        s.on("bothPlayersJoined", args -> {
            JSONObject o = firstObject(args);
            emit(new OnlineEvent.BothPlayersJoined(
                    o != null ? nullIfEmpty(o.optString("whiteUsername")) : null,
                    o != null ? nullIfEmpty(o.optString("blackUsername")) : null,
                    o != null ? toClock(o.optJSONObject("clock")) : null));
        });
        s.on("valid_moves", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            JSONArray arr = o.optJSONArray("moves");
            if (arr == null) arr = new JSONArray();
            try {
                List<Square> moves = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) moves.add(toSquare(arr.getJSONObject(i)));
                emit(new OnlineEvent.ValidMoves(moves));
            } catch (JSONException ignored) {
            }
        });
        s.on("move_broadcast", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            JSONObject result = o.optJSONObject("result");
            try {
                emit(new OnlineEvent.MoveBroadcast(
                        toSquare(o.getJSONObject("from")),
                        toSquare(o.getJSONObject("to")),
                        result != null ? nullIfEmpty(result.optString("captured")) : null,
                        result != null ? nullIfEmpty(result.optString("notation")) : null,
                        toBoard(o.getJSONArray("board")),
                        turnOf(o),
                        toClock(o.optJSONObject("clock"))
                ));
            } catch (JSONException ignored) {
            }
        });
        s.on("promotion_required", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            try {
                emit(new OnlineEvent.PromotionRequired(toSquare(o.getJSONObject("pos"))));
            } catch (JSONException ignored) {
            }
        });
        s.on("promotion_done", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            try {
                emit(new OnlineEvent.PromotionDone(toBoard(o.getJSONArray("board")), turnOf(o),
                        toClock(o.optJSONObject("clock"))));
            } catch (JSONException ignored) {
            }
        });
        s.on("invalidMove", args -> {
            JSONObject o = firstObject(args);
            emit(new OnlineEvent.InvalidMove(invalidReason(o != null ? o.optString("reason") : null)));
        });
        s.on("game_over", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            JSONObject result = o.optJSONObject("result");
            emit(new OnlineEvent.GameOverEvent(result != null ? result.optString("winner") : "",
                    nullIfEmpty(o.optString("reason"))));
        });
        s.on("match_result", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            emit(new OnlineEvent.MatchResult(
                    o.optString("winnerCode", o.optString("winner", "DRAW")),
                    nullIfEmpty(o.optString("whiteUsername")),
                    nullIfEmpty(o.optString("blackUsername")),
                    nullIfEmpty(o.optString("reason")),
                    o.optBoolean("saved", false),
                    eloPair(o, "whiteEloBefore", "whiteEloAfter"),
                    eloPair(o, "blackEloBefore", "blackEloAfter")
            ));
        });
        s.on("opponentLeft", args -> emit(new OnlineEvent.OpponentLeft()));
        s.on("draw_offered", args -> emit(new OnlineEvent.DrawOffered()));
        s.on("draw_declined", args -> emit(new OnlineEvent.DrawDeclined()));
        s.on("rematch_offered", args -> emit(new OnlineEvent.RematchOffered()));
        s.on("rematch_declined", args -> emit(new OnlineEvent.RematchDeclined()));
        s.on("rematch_unavailable", args -> emit(new OnlineEvent.RematchUnavailable()));
        s.on("opponent_disconnected", args -> {
            JSONObject o = firstObject(args);
            emit(new OnlineEvent.OpponentDisconnected(o != null ? o.optLong("graceMs", 30000) : 30000));
        });
        s.on("opponent_reconnected", args -> emit(new OnlineEvent.OpponentReconnected()));
        s.on("rejoin_failed", args -> emit(new OnlineEvent.RejoinFailed()));
        s.on("join_error", args -> {
            JSONObject o = firstObject(args);
            emit(new OnlineEvent.JoinError(o != null ? o.optString("message", ChessenaApp.text(R.string.error_join_failed)) : ChessenaApp.text(R.string.error_join_failed)));
        });
        s.on("resume_game", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            try {
                List<MoveRecord> moves = new ArrayList<>();
                JSONArray arr = o.optJSONArray("moves");
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject m = arr.getJSONObject(i);
                        String color = m.optString("color", "w");
                        moves.add(new MoveRecord(m.optString("notation", "?"), color.isEmpty() ? 'w' : color.charAt(0)));
                    }
                }
                JSONObject last = o.optJSONObject("lastMove");
                Move lastMove = last != null
                        ? new Move(toSquare(last.getJSONObject("from")), toSquare(last.getJSONObject("to")))
                        : null;
                String color = o.optString("color", "w");
                emit(new OnlineEvent.ResumeGame(
                        color.isEmpty() ? 'w' : color.charAt(0),
                        toBoard(o.getJSONArray("board")),
                        turnOf(o),
                        toClock(o.optJSONObject("clock")),
                        nullIfEmpty(o.optString("whiteUsername")),
                        nullIfEmpty(o.optString("blackUsername")),
                        moves,
                        toStringList(o.optJSONArray("whiteLost")),
                        toStringList(o.optJSONArray("blackLost")),
                        lastMove));
            } catch (JSONException ignored) {
            }
        });

        s.connect();
    }

    /** Vào trận: minutes = 3/5/10 phút mỗi bên, friend = tên người muốn thách đấu (null = ghép ngẫu nhiên) */
    public void joinGame(int minutes, String friend) {
        if (socket == null) return;
        try {
            JSONObject o = new JSONObject().put("minutes", minutes);
            if (friend != null) o.put("friend", friend);
            socket.emit("joinGame", o);
        } catch (JSONException ignored) {
        }
    }

    public void requestValidMoves(Square sq) {
        if (socket != null) socket.emit("get_valid_moves", toJson(sq));
    }

    public void requestMove(Square from, Square to) {
        if (socket == null) return;
        try {
            socket.emit("req_move", new JSONObject().put("from", toJson(from)).put("to", toJson(to)));
        } catch (JSONException ignored) {
        }
    }

    public void promote(char piece, Square pos) {
        if (socket == null) return;
        try {
            socket.emit("promote", new JSONObject().put("piece", String.valueOf(piece)).put("pos", toJson(pos)));
        } catch (JSONException ignored) {
        }
    }

    /** Sau khi kết nối lại: xin vào lại ván đang dở (không ghép trận mới) */
    public void rejoinGame() {
        if (socket != null) socket.emit("rejoin_game");
    }

    public void offerRematch() {
        if (socket != null) socket.emit("offer_rematch");
    }

    public void respondRematch(boolean accept) {
        if (socket == null) return;
        try {
            socket.emit("respond_rematch", new JSONObject().put("accept", accept));
        } catch (JSONException ignored) {
        }
    }

    public void resign() {
        if (socket != null) socket.emit("resign");
    }

    public void offerDraw() {
        if (socket != null) socket.emit("offer_draw");
    }

    public void respondDraw(boolean accept) {
        if (socket == null) return;
        try {
            socket.emit("respond_draw", new JSONObject().put("accept", accept));
        } catch (JSONException ignored) {
        }
    }

    public void disconnect() {
        if (socket != null) {
            socket.off();
            socket.disconnect();
        }
        socket = null;
    }

    private void emit(OnlineEvent e) {
        mainHandler.post(() -> {
            Listener l = listener;
            if (l != null) l.onEvent(e);
        });
    }

    private static List<String> toStringList(JSONArray arr) {
        List<String> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) list.add(arr.optString(i));
        return list;
    }

    private static OnlineEvent.Clock toClock(JSONObject o) {
        if (o == null || !o.has("w") || !o.has("b")) return null;
        return new OnlineEvent.Clock(o.optLong("w"), o.optLong("b"));
    }

    /** Lỗi kết nối (socket.io trả tiếng Anh) -> câu tiếng Việt dễ hiểu */
    private static String connectErrorMessage(String msg) {
        if ("Invalid token".equals(msg) || "No token".equals(msg)) {
            return ChessenaApp.text(R.string.error_session_expired);
        }
        return ChessenaApp.text(R.string.error_socket_unreachable);
    }

    /** Lý do server từ chối nước đi (server gửi tiếng Anh) -> tiếng Việt */
    private static String invalidReason(String reason) {
        if ("Not your turn".equals(reason)) return ChessenaApp.text(R.string.move_not_your_turn);
        if ("Not your piece".equals(reason)) return ChessenaApp.text(R.string.move_not_your_piece);
        if ("Game is not in progress".equals(reason)) return ChessenaApp.text(R.string.move_game_over);
        return ChessenaApp.text(R.string.move_invalid);
    }

    private static JSONObject firstObject(Object[] args) {
        return args.length > 0 && args[0] instanceof JSONObject ? (JSONObject) args[0] : null;
    }

    private static char turnOf(JSONObject o) {
        String t = o.optString("turn", "w");
        return t.isEmpty() ? 'w' : t.charAt(0);
    }

    /** [Elo trước, Elo sau] hoặc null nếu thiếu */
    private static double[] eloPair(JSONObject o, String beforeKey, String afterKey) {
        if (!o.has(beforeKey) || o.isNull(beforeKey) || !o.has(afterKey) || o.isNull(afterKey)) return null;
        return new double[]{o.optDouble(beforeKey), o.optDouble(afterKey)};
    }

    private static String nullIfEmpty(String s) {
        return (s == null || s.isEmpty() || s.equals("null")) ? null : s;
    }

    private static JSONObject toJson(Square sq) {
        try {
            return new JSONObject().put("r", sq.r).put("c", sq.c);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private static Square toSquare(JSONObject o) throws JSONException {
        return new Square(o.getInt("r"), o.getInt("c"));
    }

    private static String[][] toBoard(JSONArray arr) throws JSONException {
        String[][] board = new String[arr.length()][];
        for (int r = 0; r < arr.length(); r++) {
            JSONArray row = arr.getJSONArray(r);
            board[r] = new String[row.length()];
            for (int c = 0; c < row.length(); c++) board[r][c] = row.getString(c);
        }
        return board;
    }
}
