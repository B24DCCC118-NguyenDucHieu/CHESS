package com.chess.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class MatchResultRequest {
    private String whiteUsername;
    private String blackUsername;
    
    private String result;
    
    private Integer kFactor;
}

