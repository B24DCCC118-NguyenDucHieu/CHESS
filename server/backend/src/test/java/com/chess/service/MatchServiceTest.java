package com.chess.service;

import com.chess.dto.MatchResultRequest;
import com.chess.exception.ApiException;
import com.chess.model.MatchHistory;
import com.chess.model.User;
import com.chess.repository.MatchHistoryRepository;
import com.chess.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Kiểm tra cách tính Elo và việc lưu lịch sử trận (không cần database: repository được giả lập). */
class MatchServiceTest {

    private UserRepository users;
    private MatchHistoryRepository history;
    private MatchService service;
    private User white;
    private User black;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        history = mock(MatchHistoryRepository.class);
        when(history.save(any(MatchHistory.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new MatchService(users, history);
        white = user(1L, "white", 1200.0);
        black = user(2L, "black", 1200.0);
        when(users.findByUsername("white")).thenReturn(Optional.of(white));
        when(users.findByUsername("black")).thenReturn(Optional.of(black));
    }

    private static User user(long id, String name, Double elo) {
        User u = new User();
        u.setId(id);
        u.setUsername(name);
        u.setElo(elo);
        return u;
    }

    private static MatchResultRequest request(String result) {
        MatchResultRequest r = new MatchResultRequest();
        r.setWhiteUsername("white");
        r.setBlackUsername("black");
        r.setResult(result);
        return r;
    }

    @Test
    void equalPlayers_winnerGains16_loserLoses16() {
        MatchHistory mh = service.recordMatchAndUpdateElo(request("WHITE_WIN"));

        assertThat(white.getElo()).isEqualTo(1216.0);
        assertThat(black.getElo()).isEqualTo(1184.0);
        assertThat(mh.getWhiteEloBefore()).isEqualTo(1200.0);
        assertThat(mh.getWhiteEloChange()).isEqualTo(16.0);
        assertThat(mh.getBlackEloChange()).isEqualTo(-16.0);
        assertThat(mh.getResult()).isEqualTo("WHITE_WIN");
    }

    @Test
    void equalPlayers_drawChangesNothing() {
        service.recordMatchAndUpdateElo(request("DRAW"));

        assertThat(white.getElo()).isEqualTo(1200.0);
        assertThat(black.getElo()).isEqualTo(1200.0);
    }

    @Test
    void upsetWinGivesMorePoints_andTotalEloIsKept() {
        white.setElo(1600.0);
        black.setElo(1200.0);

        service.recordMatchAndUpdateElo(request("BLACK_WIN"));

        double gained = black.getElo() - 1200.0;
        assertThat(gained).isGreaterThan(16.0).isLessThan(32.0); // thắng người mạnh hơn: được nhiều hơn 16
        assertThat(white.getElo() + black.getElo()).isCloseTo(2800.0, org.assertj.core.data.Offset.offset(0.02));
    }

    @Test
    void missingEloCountsAs1200() {
        white.setElo(null);

        service.recordMatchAndUpdateElo(request("WHITE_WIN"));

        assertThat(white.getElo()).isEqualTo(1216.0);
    }

    @Test
    void validReasonAndMovesAreStored() {
        MatchResultRequest r = request("BLACK_WIN");
        r.setReason("checkmate");
        r.setMoves("f2f3 e7e5 g2g4 d8h4");

        MatchHistory mh = service.recordMatchAndUpdateElo(r);

        assertThat(mh.getReason()).isEqualTo("checkmate");
        assertThat(mh.getMoves()).isEqualTo("f2f3 e7e5 g2g4 d8h4");
    }

    @Test
    void promotionMoveIsAccepted() {
        MatchResultRequest r = request("WHITE_WIN");
        r.setMoves("a7b8n");

        assertThat(service.recordMatchAndUpdateElo(r).getMoves()).isEqualTo("a7b8n");
    }

    @Test
    void badReasonOrMovesAreDropped_butResultIsStillSaved() {
        MatchResultRequest r = request("WHITE_WIN");
        r.setReason("<script>");
        r.setMoves("e2e4; DROP TABLE users");

        MatchHistory mh = service.recordMatchAndUpdateElo(r);

        assertThat(mh.getReason()).isNull();
        assertThat(mh.getMoves()).isNull();
        assertThat(white.getElo()).isEqualTo(1216.0);
        verify(history).save(any(MatchHistory.class));
    }

    @Test
    void tooLongMoveListIsDropped() {
        MatchResultRequest r = request("DRAW");
        r.setMoves(("e2e4 e7e5 ").repeat(1000).trim());

        assertThat(service.recordMatchAndUpdateElo(r).getMoves()).isNull();
    }

    @Test
    void unknownResultIsRejected() {
        assertThatThrownBy(() -> service.recordMatchAndUpdateElo(request("WHITE_WINS")))
                .isInstanceOf(IllegalArgumentException.class);
        verify(history, never()).save(any());
    }

    @Test
    void unknownPlayerGives404() {
        MatchResultRequest r = request("WHITE_WIN");
        r.setBlackUsername("ghost");
        when(users.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordMatchAndUpdateElo(r))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
        verify(users, never()).save(any());
    }
}
