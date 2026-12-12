package com.nnk.chessena

import android.app.Application
import com.nnk.chessena.data.ChessRepository
import com.nnk.chessena.data.local.SessionStore
import com.nnk.chessena.data.local.SettingsStore
import com.nnk.chessena.data.remote.ApiClient
import com.nnk.chessena.data.socket.OnlineGameClient

/** Service locator đơn giản (không dùng Hilt cho gọn, dễ giải thích khi bảo vệ). */
class ChessenaApp : Application() {
    lateinit var session: SessionStore
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var repository: ChessRepository
        private set

    /** Mỗi ván online tạo client mới */
    fun newOnlineClient() = OnlineGameClient()

    override fun onCreate() {
        super.onCreate()
        session = SessionStore(this)
        settings = SettingsStore(this)
        repository = ChessRepository(ApiClient.create { session.cachedToken }, session)
    }
}
