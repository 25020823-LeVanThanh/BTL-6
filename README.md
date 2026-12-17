# AuctionUET — Hệ thống đấu giá trực tuyến

## Thông tin nhóm

| MSSV | Họ và tên | Vai trò chính |
|------|-----------|----------------|
| 25020754 | Đặng Trần Quang | P1 — Auth / user / ví / persistence |
| 25020830 | Vũ Hữu Thành | P2 — Catalog / vật phẩm / duyệt sản phẩm |
| 25020823 | Lê Văn Thành | P3 — Engine đấu giá / bid / thanh toán phiên |
| 25020665 | Nguyễn Phúc Lâm | P4 — UI JavaFX / envelope / admin hệ thống |

> Nhánh nộp bài: **`main`**. Commit cuối trước **23:59 ngày 18/12/2026**.

---

## 1. Mô tả bài toán và phạm vi hệ thống

**AuctionUET** là hệ thống đấu giá trực tuyến theo mô hình **Client–Server**:

- **Client** (JavaFX): giao diện cho Bidder, Seller, Admin.
- **Server** (Spring Boot): xử lý nghiệp vụ, lưu MySQL (JPA), mở **socket TCP cổng 3307** trao đổi JSON theo module `auction-protocol`.
- Hỗ trợ nhiều client đồng thời, cập nhật realtime (push) khi có bid / thay đổi phiên.

**Phạm vi:** đăng ký–đăng nhập theo vai trò; quản lý ví; catalog vật phẩm và duyệt admin; tạo/chạy phiên đấu giá; đặt giá / auto-bid; anti-sniping; thanh toán khi thắng; giám sát admin.

---

## 2. Công nghệ, môi trường và yêu cầu cài đặt

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ | Java **21** |
| Build | Maven **3.9+** |
| Client UI | JavaFX 21 (FXML) |
| Server | Spring Boot, Spring Data JPA |
| Giao tiếp | TCP socket + JSON (Gson) |
| CSDL | MySQL 8.x |
| Kiểm thử | JUnit 5 |

**Cần cài trước khi chạy:**

1. JDK 21
2. Maven 3.9+
3. MySQL đang chạy local; cấu hình `url` / `username` / `password` trong  
   `auction-server/src/main/resources/application.yml` cho máy của bạn.

---

## 3. Cấu trúc thư mục / module chính

```text
BTL-6/
├── pom.xml                 # Parent Maven (3 module)
├── auction-protocol/       # Request/Response/Push, ActionType, DTO, enum
├── auction-server/         # Spring Boot + socket :3307 + nghiệp vụ + MySQL
├── auction-client/         # Ứng dụng JavaFX
├── docs/                   # Tài liệu phân công, protocol
├── ROLES.md                # Phân công theo file
└── README.md
```

| Module | Vai trò |
|--------|---------|
| `auction-protocol` | Hợp đồng JSON chung (không chứa nghiệp vụ) |
| `auction-server` | Auth, ví, catalog, đấu giá, admin, push realtime |
| `auction-client` | UI theo role, kết nối `localhost:3307` |

Chi tiết phân công: [`ROLES.md`](ROLES.md), [`docs/WORK_BREAKDOWN.md`](docs/WORK_BREAKDOWN.md).

---

## 4. Lệnh build / chạy chương trình

Chạy từ **thư mục gốc** repo.

### Build

```bash
mvn -pl auction-protocol,auction-server,auction-client -am clean install -DskipTests
```

### Kiểm thử

```bash
mvn -pl auction-protocol,auction-server -am test
```

### Chạy Server

```bash
mvn -pl auction-server -am install -DskipTests
mvn -pl auction-server spring-boot:run
```

Hoặc:

```bash
mvn -pl auction-server -am install -DskipTests
mvn -pl auction-server exec:java
```

### Chạy Client

```bash
mvn -pl auction-client -am org.openjfx:javafx-maven-plugin:0.0.8:run
```

Hoặc (sau khi đã `install` protocol):

```bash
mvn -pl auction-client javafx:run
```

---

## 5. Thứ tự chạy Server / Client

1. **MySQL** — đảm bảo MySQL đang chạy và cấu hình trong `application.yml` đúng.
2. **Server** — mở terminal, chạy lệnh server ở mục 4, giữ cửa sổ mở. Khi thấy socket đang nghe cổng **3307** thì sẵn sàng.
3. **Client** — mở terminal khác, chạy lệnh client. Có thể mở thêm nhiều terminal và chạy lại `javafx:run` để giả lập nhiều người dùng.

**Thứ tự bắt buộc:** MySQL → Server → Client(s).

> Spring Boot còn mở HTTP cổng **8080** (nội bộ/Swagger). Client đấu giá giao tiếp qua **socket TCP 3307**, không qua HTTP.

---

## 6. Danh sách chức năng đã hoàn thành

### Tài khoản & phiên đăng nhập
- Đăng ký / đăng nhập / đăng xuất (Bidder, Seller, Admin)
- Hồ sơ, cập nhật thông tin, phân quyền theo role
- Admin khóa/mở user, quản lý danh sách user

### Ví & giao dịch
- Xem số dư, nạp / rút
- Lịch sử giao dịch ví
- Cọc / hoàn / thanh toán gắn với phiên đấu giá

### Catalog & vật phẩm (Seller / Admin)
- Đăng / sửa / xóa vật phẩm (Electronics, Art, Vehicle, …)
- Tồn kho: restock / withdraw
- Admin duyệt / từ chối sản phẩm, cấu hình duyệt

### Đấu giá (Seller / Bidder)
- Tạo phiên, start phiên, danh sách & chi tiết phiên
- Phòng đấu realtime (subscribe + push)
- Đặt giá thủ công, lịch sử bid
- Auto-bid
- Anti-sniping (gia hạn cuối phiên)
- Seller / Admin hủy phiên
- Thanh toán khi thắng, yêu cầu giao hàng / pending payments

### Admin hệ thống
- Tổng hợp tài chính, giao dịch toàn hệ thống
- Giám sát hệ thống (subscribe monitor)

### Kỹ thuật đáng chú ý
- Nhiều client đồng thời qua TCP
- Cập nhật UI realtime khi có `PushMessage`
- Xử lý lỗi nghiệp vụ (bid không hợp lệ, token hết hạn, …)
- Kiểm thử protocol / socket (JUnit)

---

## 7. Video demo

**Link video demo:** _(để trống — sẽ bổ sung sau)_

Yêu cầu khi bổ sung: video 4–6 phút, chạy thật server + nhiều client, các chức năng chính và kịch bản kỹ thuật (xử lý lỗi, đấu giá đồng thời, realtime, tính năng nâng cao).

---

## 8. Tài liệu thêm

- [`auction-client/README.md`](auction-client/README.md) — chi tiết client
- [`docs/PROTOCOL_SPLIT.md`](docs/PROTOCOL_SPLIT.md) — protocol / message
- [`docs/WORK_BREAKDOWN.md`](docs/WORK_BREAKDOWN.md) — breakdown công việc nhóm
- [`ROLES.md`](ROLES.md) — phân công theo file
