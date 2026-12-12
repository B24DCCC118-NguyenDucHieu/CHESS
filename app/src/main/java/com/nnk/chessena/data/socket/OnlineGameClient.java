package com.nnk.chessena.data.socket;

import android.os.Handler;
import android.os.Looper;

import com.nnk.chessena.BuildConfig;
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
 * Client Socket.IO nói chuyện với chess-online-server (server.js của bản web, cổng 3001).
 * Tên event giữ nguyên như bản web: joinGame, get_valid_moves, req_move, promote,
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
        Socket s;
        try {
            s = IO.socket(BuildConfig.SOCKET_URL, opts);
        } catch (URISyntaxException e) {
            emit(new OnlineEvent.ConnectError("Địa chỉ server không hợp lệ"));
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
            if (msg == null) msg = "Không kết nối được";
            emit(new OnlineEvent.ConnectError(msg));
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
        s.on("bothPlayersJoined", args -> emit(new OnlineEvent.BothPlayersJoined()));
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
                        turnOf(o)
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
                emit(new OnlineEvent.PromotionDone(toBoard(o.getJSONArray("board")), turnOf(o)));
            } catch (JSONException ignored) {
            }
        });
        s.on("invalidMove", args -> {
            JSONObject o = firstObject(args);
            String reason = o != null ? o.optString("reason") : null;
            if (reason == null || reason.isEmpty()) reason = "Nước đi không hợp lệ";
            emit(new OnlineEvent.InvalidMove(reason));
        });
        s.on("game_over", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            JSONObject result = o.optJSONObject("result");
            emit(new OnlineEvent.GameOverEvent(result != null ? result.optString("winner") : ""));
        });
        s.on("match_result", args -> {
            JSONObject o = firstObject(args);
            if (o == null) return;
            emit(new OnlineEvent.MatchResult(
                    o.optString("winnerCode", o.optString("winner", "DRAW")),
                    nullIfEmpty(o.optString("whiteUsername")),
                    nullIfEmpty(o.optString("blackUsername"))
            ));
        });
        s.on("opponentLeft", args -> emit(new OnlineEvent.OpponentLeft()));

        s.connect();
    }

    public void joinGame() {
        if (socket != null) socket.emit("joinGame");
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

    private static JSONObject firstObject(Object[] args) {
        return args.length > 0 && args[0] instanceof JSONObject ? (JSONObject) args[0] : null;
    }

    private static char turnOf(JSONObject o) {
        String t = o.optString("turn", "w");
        return t.isEmpty() ? 'w' : t.charAt(0);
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
