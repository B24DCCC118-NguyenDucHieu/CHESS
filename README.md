# Chessena – App cờ vua Android (Java + XML)

App cờ vua phong cách chess.com, **dùng lại logic cờ và backend của dự án web kì trước**
(`NamKhanh1811/Chess-Website`).

## Chức năng

| Màn hình | Chức năng | Dùng lại từ bản web |
|---|---|---|
| Trang chủ | Lối tắt chơi online / đấu máy / 2 người / câu đố / học, hiển thị Elo, thống kê | `MenuPage.tsx`, `UserInfoBar.tsx` |
| Đấu với máy | 5 mức độ (độ sâu 1–5), chọn màu quân, đồng hồ, gợi ý nước, lật bàn, đầu hàng, phong cấp | AI negamax + PST trong `chess.tsx` |
| Hai người chơi | Chơi chung một máy, có đồng hồ | `chess.tsx` (chế độ pvp) |
| Chơi trực tuyến | Ghép trận, đi quân qua Socket.IO, lưu kết quả + cập nhật Elo | `server.js`, `ChessOnlineCanvas.tsx` |
| Đăng nhập / Đăng ký | JWT lưu bằng SharedPreferences, kiểm tra dữ liệu nhập | `Login.tsx`, `Register.tsx`, `api/auth.ts` |
| Hồ sơ | Thông tin, Elo, thắng/hoà/thua, lịch sử đấu, đăng xuất | `MatchHistoryPage.tsx` |
| Xếp hạng | Bảng xếp hạng Elo, làm nổi bật người dùng | `EloRankingPage.tsx` |
| Câu đố | 8 câu đố chiến thuật, đối thủ tự đáp trả | (mới – `PuzzlePage` cũ là trang tĩnh) |
| Học cờ | Chọn quân để xem cách đi trên bàn cờ, luật chơi | (mới – `LearnPage` cũ là trang tĩnh) |
| Cài đặt | 4 theme bàn cờ, âm thanh, toạ độ, gợi ý nước đi | |

## Cấu trúc code

```
app/src/main/java/com/nnk/chessena/
├── engine/              ← LOGIC CỜ (port từ chess.tsx + ChessEngine.js)
│   ├── ChessEngine.java getMoves, canCastle, movePiece, promote, toChessNotation
│   ├── ChessAI.java     evaluateBoard (giá trị quân + PST + độ cơ động), negamax alpha-beta
│   └── Square, Move, MoveResult, GameOver, Difficulty...
├── data/
│   ├── remote/          Retrofit: ApiService (Spring Boot :8080), DTO
│   ├── socket/          OnlineGameClient (Socket.IO :3001) – giữ nguyên tên event của server.js
│   ├── local/           SessionStore (token, thay localStorage), SettingsStore (SharedPreferences)
│   └── ChessRepository.java
├── ChessenaApp.java     Application: giữ SessionStore, SettingsStore, ChessRepository
├── MainActivity.java    BottomNavigationView + 5 Fragment (Trang chủ, Câu đố, Học, Xếp hạng, Hồ sơ)
└── ui/
    ├── components/      ChessBoardView (custom View vẽ bằng Canvas), PlayerBarView, MoveListAdapter, dialog, âm thanh
    ├── navigation/      BaseActivity (edge-to-edge), Navigator (mở các Activity bằng Intent)
    ├── screens/         home, play, online, auth, profile, ranking, puzzle, learn, settings
    └── theme/           AppColors, BoardColors

app/src/main/res/layout/ ← giao diện XML: activity_*.xml, fragment_*.xml, item_*.xml
```

Kiến trúc **MVVM**: Activity/Fragment (XML) → ViewModel (LiveData) → Repository/Engine.

## Chạy app

1. Mở thư mục này bằng **Android Studio** (bản Ladybug 2024.2 trở lên) → đợi Gradle sync
   (Gradle JDK chọn JDK 17: Settings → Build Tools → Gradle → Gradle JDK).
2. Chạy backend của bản web:
   - Spring Boot: `cd chess-backend && mvn spring-boot:run` (cổng 8080)
   - Socket server: `cd chess-online-server && npm install && node server.js` (cổng 3001)
3. Địa chỉ server nằm trong `app/build.gradle.kts`:
   ```
   buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
   buildConfigField("String", "SOCKET_URL", "\"http://10.0.2.2:3001\"")
   ```
   - **Emulator**: giữ nguyên `10.0.2.2` (= localhost của máy tính).
   - **Điện thoại thật** (cùng Wi-Fi với máy tính): đổi thành IP LAN của máy tính, ví dụ `192.168.1.10`,
     và mở cổng 8080/3001 trên firewall. Khi demo cho thầy nên deploy server lên Render/Railway/VPS.
4. Chế độ **Đấu máy, 2 người, Câu đố, Học cờ** chạy offline, không cần server.

> Lưu ý: JWT_SECRET trong `server.js` phải giống secret mà Spring Boot dùng để ký token,
> nếu không socket sẽ báo `Invalid token`.

## Khác biệt so với bản web (cần biết khi bảo vệ)

- Luật giữ nguyên: **ăn được Vua là thắng** (chưa có chiếu hết, hết nước đi, bắt tốt qua đường).
  App có thêm phần cảnh báo "Chiếu!" khi Vua bị đe doạ (chỉ là hiển thị, không đổi luật).
- `canCastle` kiểm tra thêm việc Vua và Xe thật sự còn ở ô gốc (tránh lỗi nhập thành khi Xe đã bị ăn).
- Ký hiệu nước đi đầy đủ hơn: `Nxe5`, `exd5`, `O-O`, `a8=Q`.
- Bản web để **cả 2 client** gọi `POST /api/match/result` → Elo có thể bị cập nhật 2 lần.
  App chỉ cho người cầm quân Trắng gửi kết quả.
- AI chạy trên luồng nền (`ExecutorService`) với bản sao engine để không làm đứng giao diện.

## Gợi ý chia module (nhóm 4 người)

| Thành viên | Module app | Việc tiếp theo nên làm |
|---|---|---|
| A | `engine/`, `ui/screens/play/`, `ChessBoardView` | Thêm chiếu hết / hết nước đi / bắt tốt qua đường, hoàn tác nước đi |
| B | `data/socket/`, `ui/screens/online/` | Thêm event `resign`, `offer_draw`, `rematch`, đồng hồ phía server trong `server.js` |
| C | `data/remote/`, `auth/`, `profile/`, `ranking/` | Sửa hồ sơ, ảnh đại diện, xem lại ván đấu (cần lưu PGN ở backend) |
| D | `puzzle/`, `learn/`, `settings/`, `home/` | Nạp thêm câu đố (Room DB), bạn bè + thách đấu, thông báo |

## Kiểm thử

- Unit test engine: `app/src/test/java/com/nnk/chessena/engine/ChessEngineTest.java`
  (chuột phải → Run, hoặc `gradlew test`).
