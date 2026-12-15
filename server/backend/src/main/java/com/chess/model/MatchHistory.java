package com.chess.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "match_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @ToString
public class MatchHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long playerWhiteId;
    private Long playerBlackId;

    private String playerWhiteUsername;
    private String playerBlackUsername;

    private String result;

    private Double whiteEloBefore;
    private Double blackEloBefore;
    private Double whiteEloAfter;
    private Double blackEloAfter;
    private Double whiteEloChange;
    private Double blackEloChange;

    private LocalDateTime playedAt = LocalDateTime.now();
}
