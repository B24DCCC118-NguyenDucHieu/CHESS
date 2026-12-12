package com.nnk.chessena.data.remote

/*
 * DTO khớp với Spring Boot backend của bản web
 * (xem chesswebsite/src/types.ts, MatchHistoryPage.tsx, EloRankingPage.tsx).
 */

data class LoginRequest(val username: String, val password: String)

data class LoginResponse(val token: String, val user: UserDto)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val nationality: String? = null,
    val birthYear: Int? = null,
)

data class UserDto(
    val id: Long? = null,
    val username: String,
    val email: String? = null,
    val nationality: String? = null,
    val birthYear: Int? = null,
    val elo: Int? = null,
    val role: String? = null,
)

/** result: "WHITE_WIN" | "BLACK_WIN" | "DRAW" */
data class MatchResultRequest(
    val whiteUsername: String,
    val blackUsername: String,
    val result: String,
)

data class MatchItem(
    val id: Long,
    val playerWhiteUsername: String,
    val playerBlackUsername: String,
    val whiteEloBefore: Int,
    val whiteEloAfter: Int,
    val blackEloBefore: Int,
    val blackEloAfter: Int,
    val result: String,
    val playedAt: String,
)

data class RankingItem(
    val id: Long,
    val username: String,
    val elo: Int,
)
