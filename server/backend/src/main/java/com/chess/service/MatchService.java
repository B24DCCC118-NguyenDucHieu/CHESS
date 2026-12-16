package com.chess.service;

import com.chess.dto.MatchResultRequest;
import com.chess.exception.ApiException;
import org.springframework.http.HttpStatus;
import com.chess.model.MatchHistory;
import com.chess.model.User;
import com.chess.repository.MatchHistoryRepository;
import com.chess.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final UserRepository userRepository;
    private final MatchHistoryRepository matchHistoryRepository;

    // ELO helper functions
    private double expectedScore(double ratingA, double ratingB) {
        return 1.0 / (1.0 + Math.pow(10.0, (ratingB - ratingA) / 400.0));
    }

    private double clamp(double v) {
        // optional: keep decimals reasonable
        return Math.round(v * 100.0) / 100.0;
    }

    private static final Pattern REASON = Pattern.compile("^[a-z]{1,20}$");
    private static final Pattern MOVES = Pattern.compile("^$|^[a-h][1-8][a-h][1-8][qrbn]?( [a-h][1-8][a-h][1-8][qrbn]?)*$");

    @Transactional
    public MatchHistory recordMatchAndUpdateElo(MatchResultRequest req) {
        String white = req.getWhiteUsername();
        String black = req.getBlackUsername();

        if (white == null || black == null) throw new IllegalArgumentException("Both usernames required");

        User whiteUser = userRepository.findByUsername(white)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy người chơi Trắng"));
        User blackUser = userRepository.findByUsername(black)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy người chơi Đen"));

        double whiteBefore = whiteUser.getElo() == null ? 1200.0 : whiteUser.getElo();
        double blackBefore = blackUser.getElo() == null ? 1200.0 : blackUser.getElo();

        int k = req.getKFactor() != null ? req.getKFactor() : 32;

        double expectedWhite = expectedScore(whiteBefore, blackBefore);
        double expectedBlack = expectedScore(blackBefore, whiteBefore);

        double scoreWhite, scoreBlack;
        switch (req.getResult()) {
            case "WHITE_WIN": scoreWhite = 1.0; scoreBlack = 0.0; break;
            case "BLACK_WIN": scoreWhite = 0.0; scoreBlack = 1.0; break;
            case "DRAW": scoreWhite = 0.5; scoreBlack = 0.5; break;
            default:
                throw new IllegalArgumentException("Result must be WHITE_WIN | BLACK_WIN | DRAW");
        }

        double whiteAfter = whiteBefore + k * (scoreWhite - expectedWhite);
        double blackAfter = blackBefore + k * (scoreBlack - expectedBlack);

        double whiteChange = whiteAfter - whiteBefore;
        double blackChange = blackAfter - blackBefore;

        // optional: round to 2 decimals
        whiteAfter = clamp(whiteAfter);
        blackAfter = clamp(blackAfter);
        whiteChange = clamp(whiteChange);
        blackChange = clamp(blackChange);

        // persist new ratings
        whiteUser.setElo(whiteAfter);
        blackUser.setElo(blackAfter);
        userRepository.save(whiteUser);
        userRepository.save(blackUser);

        // save history
        MatchHistory mh = new MatchHistory();
        mh.setPlayerWhiteId(whiteUser.getId());
        mh.setPlayerBlackId(blackUser.getId());
        mh.setPlayerWhiteUsername(whiteUser.getUsername());
        mh.setPlayerBlackUsername(blackUser.getUsername());
        mh.setResult(req.getResult());
        mh.setWhiteEloBefore(whiteBefore);
        mh.setBlackEloBefore(blackBefore);
        mh.setWhiteEloAfter(whiteAfter);
        mh.setBlackEloAfter(blackAfter);
        mh.setWhiteEloChange(whiteChange);
        mh.setBlackEloChange(blackChange);
        // chỉ lưu khi đúng định dạng; sai thì bỏ qua chứ không làm mất kết quả trận / Elo
        mh.setReason(req.getReason() != null && REASON.matcher(req.getReason()).matches() ? req.getReason() : null);
        mh.setMoves(req.getMoves() != null && req.getMoves().length() <= 8000
                && MOVES.matcher(req.getMoves()).matches() ? req.getMoves() : null);

        return matchHistoryRepository.save(mh);
    }
}
