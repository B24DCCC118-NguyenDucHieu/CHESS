package com.chess.dto;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class MatchResultRequest {
    private String whiteUsername;
    private String blackUsername;
    
    private String result;
    
    private Integer kFactor;

    /** Lý do kết thúc ván (socket server gửi); sai định dạng thì bỏ qua, không chặn việc lưu kết quả */
    private String reason;

    /** Các nước đi cách nhau bởi dấu cách, vd "e2e4 e7e5 a7a8q"; sai định dạng thì bỏ qua */
    private String moves;
}

