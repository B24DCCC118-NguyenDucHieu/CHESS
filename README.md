# Chessena – App cờ vua Android (Java + XML)

App cờ vua Android phong cách chess.com: chơi với máy, hai người, trực tuyến, câu đố, học cờ.

## Chức năng

| Màn hình | Chức năng |
|---|---|
| Trang chủ | Lối tắt chơi online / đấu máy / 2 người / câu đố / học, hiển thị Elo, thống kê, **tiếp tục ván offline đang chơi dở** |
| Đấu với máy | 5 mức độ (độ sâu 1–5), chọn màu quân, đồng hồ, gợi ý nước, hoàn tác, lật bàn, **xin hoà** (máy chỉ đồng ý khi thế cờ cân bằng), đầu hàng, phong cấp, chiếu hết / pat / hoà; thoát app vẫn lưu ván để chơi tiếp |
| Hai người chơi | Chơi chung một máy, có đồng hồ, hoàn tác, thoả thuận hoà |
| Phân tích ván | Sau ván offline (nút **Phân tích**) hoặc khi xem lại ván online: máy chấm từng nước (tốt nhất / không chính xác ?! / sai lầm ? / sai lầm nghiêm trọng ??) và gợi ý nước nên đi |
| Chơi trực tuyến | Ghép trận ngẫu nhiên hoặc **thách đấu bạn bè theo tên** (hai người nhập tên nhau), **chọn 3 / 5 / 10 phút** (chỉ ghép người cùng thời gian), hiện tên đối thủ, server tính giờ, xin hoà, đầu hàng, đấu lại (đổi màu), mất mạng được vào lại ván trong 30 giây, rời trận bị xử thua, lưu kết quả + cập nhật Elo |
| Đăng nhập / Đăng ký | JWT lưu bằng SharedPreferences, đăng ký xong tự đăng nhập, sai mật khẩu 5 lần bị khoá 5 phút, kiểm tra dữ liệu nhập (cả app và server), báo ngay khi mất mạng |
| Hồ sơ | Thông tin, Elo, thắng/hoà/thua, **biểu đồ Elo theo từng ván**, lịch sử đấu, **xem lại từng nước của ván online**, **sửa hồ sơ** (email, quốc tịch, năm sinh), đổi mật khẩu, đăng xuất |
| Xếp hạng | Bảng xếp hạng Elo, làm nổi bật người dùng |
| Câu đố | **Câu đố hằng ngày + chuỗi ngày liên tiếp**, 23 câu đố chiến thuật (chiếu hết 1–2 nước, chĩa đôi, xiên, ghim...), có câu cầm Đen, đối thủ tự đáp trả, lưu câu đã giải; nước chiếu hết khác đáp án cũng được tính đúng |
| Học cờ | Chọn quân để xem cách đi trên bàn cờ, luật chơi |
| Cài đặt | 4 theme bàn cờ, âm thanh, toạ độ, gợi ý nước đi, **ngôn ngữ Tiếng Việt / English** (mặc định tiếng Việt) |

## Cấu trúc code

```
app/src/main/java/com/nnk/chessena/
├── engine/              ← LOGIC CỜ
│   ├── ChessEngine.java getMoves (nước hợp lệ), isSquareAttacked, canCastle, movePiece, promote, luật hoà
│   ├── ChessAI.java     evaluateBoard (giá trị quân + PST + độ cơ động), negamax alpha-beta (make/unmake, killer moves)
│   └── Square, Move, MoveResult, GameOver, Difficulty...
├── data/
│   ├── remote/          Retrofit: ApiService (Spring Boot :8080), DTO
│   ├── socket/          OnlineGameClient (Socket.IO :3001)
│   ├── local/           SessionStore (token, username), SettingsStore (SharedPreferences)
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
2. Chạy server (thư mục `server/`, xem mục dưới).
3. Chế độ **Đấu máy, 2 người, Câu đố, Học cờ** chạy offline, không cần server.

### Địa chỉ server

Mặc định app gọi `10.0.2.2` (= localhost của máy tính khi chạy trên **emulator**).
Muốn đổi thì thêm vào `local.properties` (file này không commit), rồi build lại:

```properties
# Điện thoại thật cùng Wi-Fi với máy tính: dùng IP LAN của máy tính
chessena.apiUrl=http://192.168.1.10:8080/
chessena.socketUrl=http://192.168.1.10:3001
# Hoặc server đã deploy
# chessena.apiUrl=https://chessena-backend.onrender.com/
# chessena.socketUrl=https://chessena-socket.onrender.com
```

Dùng IP LAN thì phải mở cổng 8080 và 3001 trên Windows Firewall, và cài bản **debug** (`gradlew assembleDebug`):
bản release chỉ cho phép HTTPS (trừ `10.0.2.2` / `localhost` của emulator).

### Xuất APK cài lên điện thoại thật

1. Chép `keystore.properties.example` thành `keystore.properties`, tạo keystore theo lệnh trong file
   (keystore và mật khẩu **không commit**; mất keystore thì không cập nhật được app đã cài).
2. `gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (đã ký, đã thu gọn code, ~2 MB).
3. Gửi file APK sang điện thoại và cài (cho phép "Cài ứng dụng không rõ nguồn gốc").

## Server

```
server/
├── backend/   Spring Boot (cổng 8080): đăng nhập/đăng ký (JWT), lịch sử đấu, xếp hạng, lưu kết quả + Elo
├── socket/    Socket.IO (cổng 3001): ghép trận, kiểm tra nước đi, đồng hồ, lưu kết quả qua backend
├── .env.example        mẫu cấu hình bí mật
└── docker-compose.yml  chạy MySQL + backend + socket bằng một lệnh
```

Bước chung: chép `server/.env.example` thành `server/.env` rồi điền `DB_PASSWORD`, `JWT_SECRET`,
`INTERNAL_API_KEY` (chuỗi ngẫu nhiên dài). File `.env` **không commit**.

**Cách 1 – Docker** (đơn giản nhất): `cd server && docker compose up --build`.

**Cách 2 – chạy tay** (cần JDK 17, Maven, Node 16+, MySQL 8):
- MySQL: tạo database trống một lần: `CREATE DATABASE chessdb;` (bảng do Hibernate tự tạo).
- Backend: `cd server/backend && mvn spring-boot:run`.
- Socket: `cd server/socket && npm install && npm start`.
  Đổi thời gian mỗi bên bằng `TIME_CONTROL_MS` (mặc định 600000 = 10 phút),
  thời gian chờ người mất mạng vào lại bằng `RECONNECT_GRACE_MS` (mặc định 30000 = 30 giây).

Cả hai server tự đọc `server/.env`; biến môi trường có sẵn được ưu tiên hơn.

### Deploy miễn phí (TiDB Cloud + Render)

Không cần thẻ tín dụng. Database dùng **TiDB Cloud Starter** (tương thích MySQL, miễn phí ~5 GB),
2 server chạy trên **Render** gói Free (file cấu hình: `render.yaml` ở gốc repo).

**Bước 1 – Database (TiDB Cloud)**
1. Đăng ký https://tidbcloud.com → tạo cluster **Starter** (Render trong render.yaml đặt ở virginia = us-east-1, nên chọn AWS us-east-1 cho cùng vùng).
2. Bấm **Connect** → chọn **Java / JDBC** → **Generate Password**. Ghi lại `HOST`, `USER` (dạng `xxxx.root`), `PASSWORD`.

**Bước 2 – Server (Render)**
1. Đăng ký https://render.com bằng tài khoản GitHub, cho phép truy cập repo này.
2. **New → Blueprint** → chọn repo → Render đọc `render.yaml` và tạo 2 dịch vụ `chessena-backend`, `chessena-socket`.
3. Điền các biến được hỏi:
   - `DB_URL` = `jdbc:mysql://HOST:4000/chessdb?sslMode=VERIFY_IDENTITY&createDatabaseIfNotExist=true`
   - `DB_USERNAME` = `USER`, `DB_PASSWORD` = `PASSWORD`
   - `BACKEND_URL` = địa chỉ của `chessena-backend` (vd `https://chessena-backend.onrender.com`;
     nếu chưa biết thì điền tạm, deploy xong vào dịch vụ socket → Environment sửa lại).
   - `JWT_SECRET`, `INTERNAL_API_KEY` Render tự sinh, 2 server dùng chung.
4. Đợi build xong (lần đầu ~5–10 phút). Mở `https://<backend>/api/health` thấy `{"status":"ok"}` là được.

**Bước 3 – App**: thêm vào `local.properties` rồi build lại APK (`gradlew assembleRelease`):
```properties
chessena.apiUrl=https://chessena-backend.onrender.com/
chessena.socketUrl=https://chessena-socket.onrender.com
```

**Giới hạn của gói miễn phí**
- Server **ngủ sau 15 phút** không có ai dùng; lần đầu gọi lại mất khoảng 20–60 giây.
  App tự đánh thức 2 server ngay khi mở, và chờ tối đa ~75 giây khi đăng nhập / ghép trận.
  **Trước khi demo nên mở app sẵn 1–2 phút.**
- Trong lúc có ván đang chơi, socket server tự giữ backend thức; lưu kết quả lỗi thì thử lại 3 lần.
- Render Free có 750 giờ chạy/tháng cho cả tài khoản (server ngủ thì không tính giờ).

> Lưu ý: `JWT_SECRET` của 2 server phải giống nhau, nếu không socket sẽ báo `Invalid token`.
> API `POST /api/match/result` chỉ nhận yêu cầu từ socket server (header `X-Internal-Key`),
> app không tự gửi kết quả nên người chơi không thể gửi kết quả giả.

## Ghi chú kỹ thuật (cần biết khi bảo vệ)

- Luật: **cờ vua chuẩn (FIDE)** cho mọi chế độ (đấu máy, 2 người, câu đố, online):
  nước đi phải hợp lệ (không để Vua bị chiếu), chiếu hết = thắng, pat = hoà,
  bắt Tốt qua đường, nhập thành (Vua không bị chiếu, không đi qua / vào ô bị tấn công),
  hoà do không đủ quân, luật 50 nước, lặp lại thế cờ 3 lần.
  Online do server quyết định: `server/socket/ChessEngine.js` là bản port cùng luật với `engine/ChessEngine.java`
  (test: `cd server/socket && npm test`, gồm cả perft), nên sửa luật thì phải sửa cả hai.
- `canCastle` kiểm tra Vua và Xe còn ở ô gốc, chưa di chuyển, đường trống và không ô nào bị tấn công.
- Ký hiệu nước đi: `Nxe5`, `Nbd7` (phân biệt), `exd5`, `O-O`, `a8=Q`, thêm `+` khi chiếu và `#` khi chiếu hết.
- Socket server tự lưu kết quả và cập nhật Elo khi ván kết thúc (kể cả khi người chơi thoát giữa ván),
  rồi gửi `match_result` kèm `saved` và Elo trước/sau cho app hiển thị.
- Giao thức socket server:
  - `bothPlayersJoined` gửi kèm tên 2 người chơi và đồng hồ; `move_broadcast` gửi kèm đồng hồ.
  - Event: `resign`, `offer_draw` → `draw_offered`, `respond_draw` → `draw_declined`,
    `offer_rematch` → `rematch_offered`, `respond_rematch` → `rematch_declined` / `rematch_unavailable`,
    `rejoin_game` → `resume_game` / `rejoin_failed`, `opponent_disconnected`, `opponent_reconnected`.
  - `game_over` / `match_result` có `reason`: `checkmate` | `resign` | `timeout` | `abandon` | `draw` (thoả thuận) | `stalemate` | `insufficient` | `fifty` | `repetition`.
  - Chủ động rời trận hoặc hết giờ thì bị xử thua ngay. Mất mạng giữa ván thì server giữ chỗ 30 giây:
    app tự kết nối lại và vào lại ván (cả khi app bị tắt rồi mở lại), quá hạn mới bị xử thua.
  - Chặn đi quân của đối thủ, không ghép người mới vào phòng đã kết thúc.
- AI chạy trên luồng nền (`ExecutorService`) với bản sao engine để không làm đứng giao diện.

## Phần của A + D: engine, AI, màn chơi, câu đố, học cờ, cài đặt, trang chủ

Toàn bộ phần này chạy **offline trên máy**, không cần server. Chế độ online (module B, C) dùng lại luật cờ của phần này
thông qua bản port `server/socket/ChessEngine.js`.

| Thành phần | File chính | Làm gì |
|---|---|---|
| Engine luật cờ | `engine/ChessEngine.java` | Nước đi hợp lệ, chiếu / chiếu hết / pat, nhập thành, bắt Tốt qua đường, phong cấp, các luật hoà, ký hiệu nước đi |
| AI | `engine/ChessAI.java`, `Difficulty.java` | Negamax + alpha-beta, 5 mức (độ sâu 1–5) |
| Phân tích ván | `engine/GameAnalysis.java` | Chấm từng nước đã đi so với nước tốt nhất |
| Màn chơi | `ui/screens/play/` | Chọn chế độ, đồng hồ, hoàn tác, gợi ý, xin hoà, lưu ván dở |
| Bàn cờ | `ui/components/ChessBoardView.java` | View tự vẽ bằng Canvas, nhận chạm, tô nước đi hợp lệ |
| Câu đố | `ui/screens/puzzle/` | 23 câu đố chiến thuật + câu đố hằng ngày |
| Học cờ | `ui/screens/learn/` | Cách đi từng quân và luật chơi |
| Cài đặt, Trang chủ | `ui/screens/settings/`, `home/` | Theme, âm thanh, ngôn ngữ; lối tắt, Elo, tiếp tục ván dở |

### Engine: luật cờ vua chuẩn (FIDE)

- Nước đi hợp lệ = nước giả hợp lệ (`pseudoMoves`) rồi loại nước để Vua mình bị chiếu (`leavesKingInCheck`):
  quân bị ghim không đi được, Vua không bước vào ô bị tấn công. Vua không bao giờ bị ăn.
- `isSquareAttacked` quét từ ô cần kiểm tra ra các hướng (Tốt, Mã, Vua, đường thẳng, đường chéo), không sinh nước đi.
- Nhập thành: Vua và Xe chưa đi, đường trống, Vua không bị chiếu và không đi qua / vào ô bị tấn công.
- Bắt Tốt qua đường, phong cấp (chọn Hậu / Xe / Tượng / Mã; ván tạm dừng chờ chọn rồi mới xét chiếu hết).
- Kết thúc ván: chiếu hết (`#`), pat, thiếu quân không thể chiếu hết, luật 50 nước (100 nửa nước), lặp lại thế cờ 3 lần
  (khoá thế cờ gồm bàn cờ, lượt đi, quyền nhập thành, ô bắt qua đường).
- Ký hiệu nước đi có phân biệt (`Nbd7`), chiếu `+`, chiếu hết `#`, phong cấp `a8=Q`, nhập thành `O-O` / `O-O-O`.

**Cách kiểm chứng:** perft (đếm số nước hợp lệ theo độ sâu) khớp số liệu chuẩn trên 5 thế cờ khó:
khai cuộc (độ sâu 4: 197.281), Kiwipete (độ sâu 3: 97.862), thế cờ có bắt Tốt qua đường và quân bị ghim (độ sâu 4: 43.238),
thế cờ phong cấp + nhập thành (độ sâu 3: 9.467) và thế cờ số 5 (độ sâu 3: 62.379).
Server online dùng cùng bộ perft nên hai bên luôn khớp luật.

### AI

- **Tìm kiếm:** negamax + cắt tỉa alpha-beta. Điểm theo góc nhìn bên đang tới lượt; chiếu hết có điểm rất cao
  (càng sớm càng tốt), pat có điểm 0, nên mức Dễ vẫn không bỏ lỡ nước chiếu hết trong 1 nước.
- **Đánh giá:** giá trị quân + bảng vị trí quân (PST) + 5 × (độ cơ động Trắng − độ cơ động Đen).
- **Độ khó:** Dễ (1), Trung bình (2), Khó (3), Chuyên gia (4), Kiện tướng (5) nửa nước.
- **Chọn nước ở gốc:** cộng nhiễu ngẫu nhiên ±4 để máy không đi lặp lại y hệt. Nước kém hơn nước tốt nhất quá 8 điểm
  không thể thắng nhiễu nên bị cắt ngay ở gốc. Điểm chiếu hết không bị cộng nhiễu để luôn chọn nước chiếu hết nhanh nhất.
- **Giới hạn thời gian:** từ độ sâu 4 trở lên, máy tìm trước ở độ sâu thấp hơn một bậc, rồi tìm ở độ sâu đầy đủ trong tối đa
  3 giây. Hết giờ thì dùng kết quả của bậc thấp hơn, nên điện thoại yếu vẫn không bị treo.
- **AI chạy trên luồng nền** (`ExecutorService`) với bản sao engine (`copyForSearch`), giao diện không bị đứng.

**Tối ưu tốc độ** (kết quả đo trên JVM máy tính, độ sâu 5: nhanh hơn khoảng 1,8 lần, nước chọn không đổi):

| Kỹ thuật | Tác dụng |
|---|---|
| `makeMove` / `unmakeMove` tại chỗ | Không còn sao chép cả bàn cờ ở mỗi nút; chỉ ghi lại phần thay đổi (quân đi, quân bị ăn, bắt qua đường, cờ nhập thành đóng gói 6 bit) rồi khôi phục |
| `genLegal` sinh nước bằng số nguyên | Mỗi nước là một `int` (`fr<<9 \| fc<<6 \| tr<<3 \| tc`) ghi vào bộ đệm dùng lại theo từng tầng, không tạo `Move` / `Square` / `List` |
| `hasLegalMoveFast`, `pseudoMobility` | Ở nút lá chỉ cần biết còn nước đi không và đếm độ cơ động, không cấp phát bộ nhớ |
| Sắp xếp nước: MVV-LVA + killer moves | Nước ăn quân giá trị cao bằng quân rẻ được thử trước, rồi tới nước yên lặng từng gây cắt tỉa ở nhánh anh em; alpha-beta cắt sớm hơn |
| Chọn nước kiểu lười | Mỗi lần chỉ lấy nước có điểm cao nhất còn lại, nếu cắt tỉa sớm thì không phải sắp xếp cả danh sách |

Thứ tự nước chỉ ảnh hưởng tốc độ, không ảnh hưởng điểm tìm ra, nên điểm số và nước chọn giống hệt bản chưa tối ưu
(đã so điểm trên 66 thế cờ và 792 quyết định với cùng seed ngẫu nhiên).

### Màn chơi và bàn cờ

- `PlaySetupActivity` chọn chế độ (đấu máy / hai người), mức độ, màu quân, thời gian; `GameConfig` giữ cấu hình ván.
- `GameViewModel` giữ trạng thái ván (`GameUiState` qua LiveData): chạm chọn quân / đi quân, đồng hồ (dừng khi ván kết thúc),
  hoàn tác, gợi ý nước, xin hoà (máy chỉ đồng ý khi thế cờ cân bằng), đầu hàng, phong cấp; **lưu ván đang chơi dở**
  (`SavedGameStore`) để thoát app rồi vào lại vẫn chơi tiếp.
- `ChessBoardView` là custom View vẽ bàn cờ, quân, nước đi hợp lệ, nước vừa đi và ô bị chiếu bằng Canvas; theme màu lấy từ `BoardColors`.

### Câu đố, học cờ, cài đặt, trang chủ

- **Câu đố:** 23 câu chiến thuật (chiếu hết 1–2 nước, chĩa đôi, xiên, ghim...), có câu cầm Đen, đối thủ tự đáp trả,
  lưu câu đã giải. Câu kết thúc bằng chiếu hết thì **mọi nước chiếu hết đều được tính đúng**, không chỉ đáp án mẫu.
  Câu đố hằng ngày chọn theo ngày và tính chuỗi ngày liên tiếp.
- **Học cờ:** chọn quân để xem cách đi trên bàn cờ, kèm phần luật chơi (chiếu hết, pat, hoà cờ).
- **Cài đặt:** 4 theme bàn cờ, âm thanh, hiện toạ độ, gợi ý nước đi, ngôn ngữ Tiếng Việt / English.
- **Trang chủ:** lối tắt tới các chế độ, Elo và thống kê, nút tiếp tục ván offline đang chơi dở.

### Hạn chế đã biết và hướng phát triển

- AI chưa có sách khai cuộc và chưa có kiến thức riêng về tàn cuộc nên có thể đi vòng khi đang thắng.
- Có thể thêm bảng băm vị trí (transposition table) để tìm sâu hơn trong cùng thời gian.

## Chia module

| Thành viên | Module app | Việc tiếp theo nên làm |
|---|---|---|
| A | `engine/`, `ui/screens/play/`, `ChessBoardView` | Mở sách khai cuộc, phân tích sâu hơn ở chế độ nền |
| B | `data/socket/`, `ui/screens/online/` | Thông báo khi có người thách đấu, xem người khác đấu |
| C | `data/remote/`, `auth/`, `profile/`, `ranking/` | Ảnh đại diện, quên mật khẩu qua email |
| D | `puzzle/`, `learn/`, `settings/`, `home/` | Nạp câu đố từ server, danh sách bạn bè |

## Kiểm thử

- Unit test app (`gradlew test`): luật cờ, perft, bộ sinh nước nhanh của AI + câu đố (`engine/ChessEngineTest.java`),
  kiểm tra form đăng ký / đổi mật khẩu / sửa hồ sơ (`ui/ValidationTest.java`, `ui/ProfileValidationTest.java`), xem lại ván (`ui/ReplayTest.java`),
  phân tích ván (`engine/GameAnalysisTest.java`), câu đố hằng ngày (`ui/DailyPuzzleTest.java`), xin hoà với máy (`DrawOfferTest`), thách đấu bạn bè (`FriendChallengeTest`).
- Unit test backend (`cd server/backend && mvn test`): tính Elo + lưu lịch sử trận (`MatchServiceTest`),
  đăng ký / đăng nhập / đổi mật khẩu / sửa hồ sơ (`UserServiceTest`), khoá khi sai mật khẩu nhiều lần (`LoginAttemptServiceTest`), ràng buộc form đăng ký (`RegisterRequestValidationTest`).
  Không cần database: repository được giả lập bằng Mockito.
- Unit test socket server (`cd server/socket && npm test`): luật cờ phía server, perft, ghi nước đi.