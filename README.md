# AuctionUET

Hệ thống đấu giá trực tuyến: client JavaFX nói JSON qua TCP, server lắng nghe cổng **3307**.

## Yêu cầu

- JDK 21
- Maven 3.9 trở lên

Các lệnh chạy từ thư mục gốc của repo.

## Chạy server socket

```powershell
mvn -pl auction-server -am compile
mvn -pl auction-server -am exec:java
```

Dòng `Auction socket đang nghe cổng 3307` nghĩa là server sẵn sàng. Giữ cửa sổ đó mở.

`AuctionServer` nhận mỗi dòng JSON `Request` (`action`, `data`, `token`) và trả một dòng `Response` (`type=RESPONSE`, `status`, `message`, `data`). Tin realtime là một dòng `type=PUSH`.

Hiện socket xử lý:

- `PING`, `LOGIN`, `LOGOUT`
- Admin: `GET_ALL_USERS`, `UPDATE_USER_STATUS`, `ADMIN_CANCEL_AUCTION`, `GET_FINANCIAL_SUMMARY`, `GET_GLOBAL_TRANSACTIONS`, `SUBSCRIBE_SYSTEM_MONITOR`, `UNSUBSCRIBE_SYSTEM_MONITOR`

`LOGIN` đúng trả `status=OK`, `data.token`, `data.user` (`id`, `username`, `fullName`, `email`, `role`) và `data.mustChangePassword`. Sai mật khẩu trả `UNAUTHORIZED`. Token hết hạn trả `ERROR` với câu “Token không hợp lệ hoặc đã hết hạn”.

Action của catalog, ví và đặt giá (`CREATE_ITEM`, `PLACE_BID`, …) vẫn trả envelope `ERROR` cho đến khi handler tương ứng được gắn vào `RequestRouter`. Không đổi service của các phần đó ở đây.

## Chạy client

Cửa sổ server vẫn mở, rồi:

```powershell
mvn -pl auction-client -am javafx:run
```

Client mặc định nối `localhost:3307`. Đăng nhập gửi `LOGIN`. Chi tiết client nằm trong `auction-client/README.md`.

Module client còn phụ thuộc DTO của auth, sản phẩm và phiên đấu giá. Các class đó chưa có trong `auction-protocol` thì lệnh client chưa biên dịch được.

## Kiểm thử

```powershell
mvn -pl auction-protocol,auction-server -am test
```

- `EnvelopeSmokeTest`: `Request`, `Response`, `PushMessage`, `NetworkGson` và `LocalDateTime` ISO-8601.
- `SocketEnvelopeTest`: nối cổng thật, kiểm tra `PING` và `LOGIN`.

GitHub Actions chạy cùng lệnh đó khi có pull request vào `main` hoặc `dev`.
