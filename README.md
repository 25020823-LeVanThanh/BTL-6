# AuctionUET

Hệ thống đấu giá trực tuyến: client JavaFX nói JSON qua TCP, server lắng nghe cổng **3307**.

## Yêu cầu

- JDK 21
- Maven 3.9 trở lên

Các lệnh chạy từ thư mục gốc của repo.

## Chạy server

`AuctionServer.main` và `ServerApp.main` cùng gọi Spring Boot. Một context vừa chạy timer (`AuctionTimerTask`) vừa mở socket 3307 trên cùng `AuctionService` / `WalletService`. Không cần MySQL: dữ liệu nằm ở JSON.

```powershell
mvn -pl auction-server -am compile
mvn -pl auction-server -am exec:java
```

Dòng `Auction socket đang nghe cổng 3307` nghĩa là server sẵn sàng. Giữ cửa sổ đó mở. Không có cổng HTTP.

`AuctionServer` nhận mỗi dòng JSON `Request` (`action`, `data`, `token`) và trả một dòng `Response` (`type=RESPONSE`, `status`, `message`, `data`). Tin realtime là một dòng `type=PUSH`.

Hiện socket xử lý:

- `PING`, `LOGIN`, `LOGOUT`
- Admin: `GET_ALL_USERS`, `UPDATE_USER_STATUS`, `ADMIN_CANCEL_AUCTION`, `GET_FINANCIAL_SUMMARY`, `GET_GLOBAL_TRANSACTIONS`, `SUBSCRIBE_SYSTEM_MONITOR`, `UNSUBSCRIBE_SYSTEM_MONITOR`
- Phiên và giá: `CREATE_AUCTION`, `START_AUCTION`, `GET_AUCTIONS`, `GET_AUCTION_DETAIL`, `PAY_AUCTION`, `GET_MY_PENDING_PAYMENTS`, `SUBSCRIBE`, `UNSUBSCRIBE`, `PLACE_BID`, `GET_BID_HISTORY`, `SET_AUTO_BID`, `CANCEL_AUTO_BID`, `CHECK_AUTO_BID`

`LOGIN` đúng trả `status=OK`, `data.token`, `data.user` (`id`, `username`, `fullName`, `email`, `role`) và `data.mustChangePassword`. Sai mật khẩu trả `UNAUTHORIZED`. Token hết hạn trả `ERROR` với câu “Token không hợp lệ hoặc đã hết hạn”.

Catalog và ví (`CREATE_ITEM`, `GET_WALLET`, `DEPOSIT`, …) vẫn trả `ERROR` “Chưa gắn handler” cho đến khi người 1 và người 2 gắn vào `RequestRouter`.

## Chạy client

Cửa sổ server vẫn mở, rồi:

```powershell
mvn -pl auction-client -am javafx:run
```

Client mặc định nối `localhost:3307`. Đăng nhập gửi `LOGIN`. Chi tiết client nằm trong `auction-client/README.md`. Không có lớp mock. `getTotalBalance`, `getCreatedAt`, `getDescription` và ctor `UserDTO` 3 tham số do người 1 thêm; client giữ nguyên lời gọi.

## Kiểm thử

```powershell
mvn -pl auction-protocol,auction-server -am test
```

- `EnvelopeSmokeTest`: `Request`, `Response`, `PushMessage`, `NetworkGson` và `LocalDateTime` ISO-8601.
- `SocketEnvelopeTest`: nối cổng thật, kiểm tra `PING` và `LOGIN`.
- `SocketSpringContextTest`: socket và timer nằm trong cùng Spring context.

GitHub Actions chạy cùng lệnh đó khi có pull request vào `main` hoặc `dev`.
