package com.chess.repository;

import com.chess.model.MatchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchHistoryRepository extends JpaRepository<MatchHistory, Long> {
    List<MatchHistory> findByPlayerWhiteUsernameOrPlayerBlackUsernameOrderByPlayedAtDesc(String whiteUsername, String blackUsername);
}
