package com.nnk.chessena.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Các endpoint Spring Boot (cổng 8080) mà bản web đang gọi. */
interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): UserDto

    @GET("api/user/me")
    suspend fun me(): UserDto

    @GET("api/match/history/{username}")
    suspend fun history(@Path("username") username: String): List<MatchItem>

    @GET("api/match/ranking")
    suspend fun ranking(): List<RankingItem>

    @POST("api/match/result")
    suspend fun postResult(@Body body: MatchResultRequest): Response<ResponseBody>
}
