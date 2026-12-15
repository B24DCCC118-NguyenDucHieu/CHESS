package com.chess.controller;

import com.chess.dto.MatchResultRequest;
import com.chess.model.MatchHistory;
import com.chess.repository.MatchHistoryRepository;
import com.chess.service.MatchService;
import com.chess.service.UserService;
import com.chess.dto.PlayerRankingDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@RestController
@RequestMapping("/api/match")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class MatchController {

    private final MatchService matchService;
    private final MatchHistoryRepository matchHistoryRepository;
    private final UserService userService;

    @Value("${internal.api-key}")
    private String internalApiKey;

    // Chỉ socket server được gọi (kèm header X-Internal-Key) khi ván kết thúc,
    // để người chơi không tự gửi kết quả giả lên server.
    @PostMapping("/result")
    public ResponseEntity<?> postResult(@RequestHeader(value = "X-Internal-Key", required = false) String key,
                                        @RequestBody MatchResultRequest req) {
        if (key == null || !MessageDigest.isEqual(
                key.getBytes(StandardCharsets.UTF_8), internalApiKey.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        MatchHistory saved = matchService.recordMatchAndUpdateElo(req);
        return ResponseEntity.ok(saved);
    }

    // Get history for a username
    @GetMapping("/history/{username}")
    public ResponseEntity<?> getHistory(@PathVariable String username) {
        List<MatchHistory> list = matchHistoryRepository.findByPlayerWhiteUsernameOrPlayerBlackUsernameOrderByPlayedAtDesc(username, username);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/ranking")
        public List<PlayerRankingDTO> getRanking() {
            return userService.getTopPlayers();  
        }

}
