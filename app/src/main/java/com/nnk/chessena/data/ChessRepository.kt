package com.nnk.chessena.data

import com.nnk.chessena.data.local.SessionStore
import com.nnk.chessena.data.remote.ApiService
import com.nnk.chessena.data.remote.LoginRequest
import com.nnk.chessena.data.remote.MatchItem
import com.nnk.chessena.data.remote.MatchResultRequest
import com.nnk.chessena.data.remote.RankingItem
import com.nnk.chessena.data.remote.RegisterRequest
import com.nnk.chessena.data.remote.UserDto
import retrofit2.HttpException
import java.io.IOException

class ChessRepository(
    private val api: ApiService,
    private val session: SessionStore,
) {
    suspend fun login(username: String, password: String): Result<UserDto> = safe {
        val res = api.login(LoginRequest(username.trim(), password))
        session.save(res.token, res.user.username)
        res.user
    }

    suspend fun register(req: RegisterRequest): Result<UserDto> = safe { api.register(req) }

    suspend fun me(): Result<UserDto> = safe { api.me() }

    suspend fun history(username: String): Result<List<MatchItem>> = safe {
        api.history(username).sortedByDescending { it.playedAt }
    }

    suspend fun ranking(): Result<List<RankingItem>> = safe { api.ranking().sortedByDescending { it.elo } }

    suspend fun postResult(white: String, black: String, result: String): Result<Unit> = safe {
        val r = api.postResult(MatchResultRequest(white, black, result))
        if (!r.isSuccessful) throw HttpException(r)
    }

    suspend fun logout() = session.clear()

    private suspend fun <T> safe(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        val body = e.response()?.errorBody()?.string()?.take(200)
        val msg = when (e.code()) {
            401, 403 -> "Sai tài khoản/mật khẩu hoặc phiên đăng nhập đã hết hạn"
            else -> body?.takeIf { it.isNotBlank() } ?: "Lỗi máy chủ (${e.code()})"
        }
        if (e.code() == 401) session.clear()
        Result.failure(Exception(msg))
    } catch (e: IOException) {
        Result.failure(Exception("Không kết nối được máy chủ. Kiểm tra mạng và địa chỉ server."))
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Có lỗi xảy ra"))
    }
}
