# Sơ đồ Breakdown công việc — BTL-6 AuctionUET

> Tài liệu nộp / trình giảng viên: **ai làm gì, chức năng nào, file/API nào**.  
> Nguồn khớp code: [`ROLES.md`](../ROLES.md) · [`PROTOCOL_SPLIT.md`](./PROTOCOL_SPLIT.md) · `auction-protocol` · `auction-client` · `auction-server`.

---

## 1. Tổng quan hệ thống (kiến trúc)

```mermaid
flowchart LR
  subgraph P4["Người 4 — Client JavaFX"]
    UI[Màn hình FXML / Controller]
    NetC[network/*Client]
  end

  subgraph PROTO["auction-protocol — hợp đồng chung"]
    Env[Request / Response / Push / ActionType]
    DTO[DTO + Enum theo domain]
  end

  subgraph SRV["auction-server :3307"]
    Router[RequestRouter / Socket]
    P1[Người 1 Auth·User·Wallet·Repo]
    P2[Người 2 Item·Catalog·Duyệt]
    P3[Người 3 Auction·Bid·Thanh toán]
    P4S[Người 4 Admin hệ thống]
  end

  UI --> NetC
  NetC -->|JSON socket| Env
  Env --> Router
  Router --> P1 & P2 & P3 & P4S
  DTO --- P1 & P2 & P3 & P4S
```

| Module | Vai trò |
|--------|---------|
| `auction-client` | UI JavaFX, gọi socket, hiển thị realtime |
| `auction-protocol` | Message + DTO + Enum — **không chứa nghiệp vụ** |
| `auction-server` | Socket server, service, JPA/MySQL, scheduler, push |

---

## 2. Breakdown 4 thành viên (tóm tắt 1 trang)

| # | Domain chính | Trách nhiệm cốt lõi | Không làm |
|:-:|--------------|---------------------|-----------|
| **1** | Auth / User / Wallet / Persistence | Đăng ký–đăng nhập–session–quyền; ví nạp/rút/lịch sử; **mọi repository lưu DB** | Không làm UI; không viết engine bid |
| **2** | Item / Catalog / Duyệt SP | CRUD vật phẩm, tồn kho, tìm kiếm; admin duyệt sản phẩm | Không đổi cách lưu file/DB (gọi repo P1); không engine đấu giá |
| **3** | Auction / Bid / Payment phiên | Tạo/start/hủy phiên; đặt giá; auto-bid; anti-sniping; cọc/hoàn/thanh toán phiên; push realtime | Không duyệt catalog; không tự viết I/O JSON |
| **4** | UI + Envelope + Admin hệ thống | Toàn bộ màn JavaFX; `Request`/`Response`/`ActionType`; admin user/tài chính/monitor; README/CI | Không sửa `repository/`; không tự bịa DTO domain người khác |

```mermaid
mindmap
  root((BTL-6 AuctionUET))
    Người 1
      Đăng ký / Đăng nhập / Logout
      Hồ sơ · Session · Quyền
      Ví · Nạp · Rút · Lịch sử GD
      Repository / Persistence
    Người 2
      Đăng / Sửa / Xóa vật phẩm
      Tồn kho restock / withdraw
      Duyệt SP Admin
      Danh mục · Tìm kiếm
    Người 3
      Tạo / Start / Hủy phiên
      Đặt giá · Auto-bid
      Anti-sniping · Timer
      Thanh toán phiên · Push bid
    Người 4
      Toàn bộ UI JavaFX
      Socket client · Envelope
      Admin users / finance / monitor
      Đóng gói · README · CI
```

---

## 3. Ma trận chức năng × người phụ trách

| Chức năng (người dùng thấy) | Owner chính | Hỗ trợ / phụ thuộc |
|-----------------------------|:-----------:|--------------------|
| Đăng ký tài khoản (Bidder/Seller) | **1** | 4 (UI Register) |
| Đăng nhập + chọn vai trò BIDDER/SELLER/ADMIN | **1** | 4 (UI Login) |
| Đăng xuất · đổi mật khẩu · cập nhật hồ sơ | **1** | 4 (UI Profile) |
| Xem số dư / nạp / rút / lịch sử giao dịch ví | **1** (+ logic HOLD/REFUND/PAYMENT gắn **3**) | 4 (UI Wallet) |
| Đăng vật phẩm (Electronics/Art/Vehicle) | **2** | 4 (UI CreateItem) |
| Quản lý “Vật phẩm của tôi” · lịch sử SP | **2** | 4 (UI MyItems / ItemHistory) |
| Thêm hàng / rút hàng (tồn kho) | **2** | 4 (UI overlay stock) |
| Admin duyệt / từ chối sản phẩm · cấu hình duyệt | **2** | 4 (UI AdminItems) |
| Tạo phiên đấu giá · chọn số lượng từ kho | **3** | 2 (stock), 4 (UI CreateAuction) |
| Start phiên · danh sách · chi tiết phiên | **3** | 4 (UI AuctionList / Detail) |
| Phòng đấu realtime · lịch sử bid · biểu đồ giá | **3** | 4 (UI Bidding / Detail chart) |
| Auto-bid · đặt giá giọng nói (client) | **3** (server auto-bid) | 4 (UI mic / VoiceConfig) |
| Anti-sniping (gia hạn cuối phiên) | **3** | 4 (banner UI) |
| Hủy phiên (seller / admin) | **3** / **4** (admin cancel API) | 4 (UI) |
| Thanh toán khi thắng · giao hàng | **3** | 4 (UI Payment / Checkout) |
| Admin khóa user · danh sách user | **4** | 1 (User/Account model) |
| Admin tài chính / giao dịch toàn hệ thống | **4** | 1 (Transaction), 3 (payment) |
| Admin giám sát hệ thống (push monitor) | **4** | — |
| Envelope socket + ActionType + CI/README | **4** | Cả nhóm thống nhất DTO |

---

## 4. Chi tiết theo từng người

### 4.1 Người 1 — Tài khoản, quyền, lưu dữ liệu, ví

#### Chức năng phải có

1. Đăng ký user theo role (BIDDER / SELLER / ADMIN phía server).
2. Đăng nhập theo **username + role** (cùng tên, khác role = tài khoản khác).
3. Logout, session/token, kiểm tra tài khoản bị khóa.
4. CRUD / lấy hồ sơ; đổi mật khẩu; cập nhật thông tin cá nhân.
5. Phân quyền (`PermissionService`): ai được tạo SP, mở phiên, …
6. Ví: số dư khả dụng / đóng băng; nạp (`DEPOSIT`); rút (`WITHDRAW`); lịch sử giao dịch user.
7. **Toàn bộ persistence**: repository JPA/impl — user, product, auction, bid, transaction, …

#### `ActionType` (handler server)

`PING` · `LOGIN` · `REGISTER` · `LOGOUT` · `GET_PROFILE` · `UPDATE_PROFILE` · `GET_WALLET` · `DEPOSIT` · `WITHDRAW` · `GET_MY_TRANSACTIONS`

#### Protocol (DTO / Enum) — Người 1

| Loại | File |
|------|------|
| Enum | `UserRole`, `AccountStatus`, `TransactionType` |
| Request | `LoginRequestDTO`, `RegisterRequestDTO`, `UpdateProfileRequestDTO`, `AmountRequestDTO` |
| Response | `LoginResponseDTO`, `UserDTO`, `WalletResponseDTO`, `TransactionDTO` |
| Util (server) | `PasswordUtils`, `AccountKeys` (username#ROLE) |

#### File server chính

| Nhóm | Path gợi ý |
|------|------------|
| Model | `User`, `Account`, `Role`, `Bidder`, `Seller`, `Admin`, `Session`, `Wallet` |
| Service | `AuthService`(+Impl), `UserService`, `PermissionService`, `SessionService` |
| Network | `AuthController` (REST nếu có) + nhánh auth/wallet trong `RequestRouter` |
| Repo | `auction-server/.../repository/**` (impl + jpa) |

#### UI phụ thuộc (Người 4 gọi API)

`LoginView` · `RegisterView` · `ProfileView` · `WalletView` · `PaymentCheckoutView` (nạp)

---

### 4.2 Người 2 — Catalog sản phẩm & duyệt

#### Chức năng phải có

1. Seller tạo / cập nhật / xóa vật phẩm (kèm loại Electronics / Art / Vehicle).
2. Quản lý tồn kho: restock, withdraw, xem lịch sử kho.
3. Lấy danh sách “vật phẩm của tôi”; lịch sử phiên gắn item.
4. Admin: danh sách chờ duyệt; duyệt / từ chối; cấu hình duyệt tự động.
5. Danh mục + tìm kiếm / lọc sản phẩm (service search).

#### `ActionType` (handler server)

`CREATE_ITEM` · `UPDATE_ITEM` · `DELETE_ITEM` · `GET_MY_ITEMS` · `GET_ITEM_AUCTION_HISTORY` · `RESTOCK_ITEM` · `WITHDRAW_ITEM` · `GET_ITEM_STOCK_HISTORY` · `GET_ITEMS_FOR_APPROVAL` · `UPDATE_ITEM_APPROVAL_STATUS` · `GET_ITEM_APPROVAL_SETTINGS` · `UPDATE_ITEM_APPROVAL_SETTINGS`

#### Protocol (DTO / Enum) — Người 2

| Loại | File |
|------|------|
| Enum | `ItemType`, `ItemCondition`, `ItemApprovalStatus`, `ProductStatus`, `StockChangeType` |
| Request | `CreateItemRequestDTO`, `ItemIdRequestDTO`, `RestockItemRequestDTO`, `UpdateItemApprovalStatusRequestDTO`, `UpdateItemApprovalSettingsRequestDTO` |
| Response | `ItemDTO`, `ItemApprovalSettingsDTO` (+ DTO lịch sử kho nếu có) |

#### File server chính

| Nhóm | Path gợi ý |
|------|------------|
| Model | `Product`, `Category`, `Item` (+ Electronics/Art/Vehicle), stock history |
| Service | `ProductService`, `CategoryService`, `ProductSearchService`, `StockService` |
| Network | `ItemHandler`, `StockHandler` |

#### UI phụ thuộc (Người 4)

`CreateItemView` · `MyItemsView` · `ItemHistoryView` · `AdminItemsView` · `AdminItemDetailView`

---

### 4.3 Người 3 — Engine đấu giá, bid, thanh toán phiên

#### Chức năng phải có

1. Tạo phiên (trừ kho theo `quantity`); start OPEN → RUNNING.
2. Đặt giá tay; validate bước giá / số dư cọc; concurrency an toàn.
3. Auto-bid (set / cancel / check trạng thái).
4. Subscribe phòng đấu; push `BID_UPDATE`, `AUCTION_EXTENDED`, `AUCTION_STARTED/ENDED/CANCELED`.
5. Anti-sniping: cửa sổ cuối + gia hạn.
6. Timer tự mở/đóng phiên; chọn winner → `WAITING_PAYMENT`.
7. Thanh toán phiên thắng; hoàn cọc người thua; seller hủy phiên (hoàn kho khi cần).
8. Yêu cầu giao hàng sau khi thanh toán.

#### `ActionType` (handler server)

`CREATE_AUCTION` · `START_AUCTION` · `GET_AUCTIONS` · `GET_AUCTION_DETAIL` · `SELLER_CANCEL_AUCTION` · `PLACE_BID` · `GET_BID_HISTORY` · `SUBSCRIBE` · `UNSUBSCRIBE` · `SET_AUTO_BID` · `CANCEL_AUTO_BID` · `CHECK_AUTO_BID` · `PAY_AUCTION` · `GET_MY_PENDING_PAYMENTS` · `REQUEST_DELIVERY`

#### Push (Người 3 phát)

`BID_UPDATE` · `AUCTION_EXTENDED` · `AUCTION_STARTED` · `AUCTION_ENDED` · `AUCTION_CANCELED`

#### Protocol (DTO / Enum) — Người 3

| Loại | File |
|------|------|
| Enum | `AuctionStatus`, `BidType`, `AutoBidStatus` |
| Request | `CreateAuctionRequestDTO`, `AuctionIdRequestDTO` (auction/bid), `PlaceBidRequestDTO`, `SetAutoBidRequestDTO` |
| Response | `AuctionDTO`, `BidDTO`, `AutoBidConfigDTO` |
| Push | `PushEvents` (BidUpdate, Extended, Started, Ended, Canceled) |

#### File server chính

| Nhóm | Path gợi ý |
|------|------------|
| Model | `Auction`, `LiveAuction`, `Bid`, `BidTransaction`, `AutoBidConfig` |
| Service | `AuctionService`, `BidService`, `WalletService` (HOLD/REFUND/PAYMENT), `TransactionService` |
| Scheduler | `AuctionTimerTask` |
| Network | `BidController` / nhánh auction·bid trong router; `BidSubscribeSupport` |
| Exception | `InvalidBidException`, `AuctionClosedException` |

#### UI phụ thuộc (Người 4)

`CreateAuctionView` · `AuctionListView` · `AuctionDetailView` · `BiddingView` (+ chart live) · `PaymentView`

---

### 4.4 Người 4 — UI/UX, envelope, admin hệ thống, đóng gói

#### Chức năng phải có

1. Toàn bộ màn JavaFX (đăng nhập có chọn role, dashboard theo role, seller/bidder/admin).
2. Socket client: kết nối `localhost:3307`, gửi `Request`, nhận `Response` / `PushMessage`.
3. Envelope protocol: `Request`, `Response`, `PushMessage`, `ActionType`, `PushActionType`, `MessageSerializer`, `NetworkGson`.
4. Admin: quản lý user (khóa/mở), hủy phiên admin, tổng hợp tài chính, giao dịch toàn cục, system monitor + push.
5. README chạy dự án; CI (`.github/workflows` nếu có).

#### `ActionType` (handler server — admin hệ thống)

`GET_ALL_USERS` · `UPDATE_USER_STATUS` · `DELETE_USER` · `UPDATE_ROLE` · `ADMIN_CANCEL_AUCTION` · `GET_FINANCIAL_SUMMARY` · `GET_GLOBAL_TRANSACTIONS` · `SUBSCRIBE_SYSTEM_MONITOR` · `UNSUBSCRIBE_SYSTEM_MONITOR`

#### Push (Người 4)

`SYSTEM_MONITOR_UPDATED`

#### Màn hình UI (liệt kê đủ)

| Màn | FXML / Controller | Role chính |
|-----|-------------------|------------|
| Khung auth | `MainView` / `MainController` | Tất cả |
| Đăng nhập (+ chọn role) | `LoginView` / `LoginController` | Tất cả |
| Đăng ký | `RegisterView` / `RegisterController` | Bidder/Seller |
| Dashboard / điều hướng | `DashboardView` | Theo role |
| Trang chủ | `HomeView` | — |
| Vật phẩm của tôi | `MyItemsView` | Seller |
| Đăng SP | `CreateItemView` | Seller |
| Tạo phiên | `CreateAuctionView` | Seller |
| Danh sách phiên | `AuctionListView` | Bidder/Seller |
| Chi tiết phiên + chart kết thúc | `AuctionDetailView` | — |
| Phòng đấu + chart live | `BiddingView` | Bidder |
| Lịch sử SP | `ItemHistoryView` | Seller |
| Thanh toán / checkout | `PaymentView`, `PaymentCheckoutView` | Winner / nạp tiền |
| Ví | `WalletView` | — |
| Hồ sơ | `ProfileView` | — |
| Voice config | `VoiceConfigView` | Bidder |
| Admin users | `AdminUsersView` | Admin |
| Admin duyệt SP | `AdminItemsView`, `AdminItemDetailView` | Admin |
| Admin tài chính | `AdminFinancialView` | Admin |
| Admin monitor | `AdminSystemMonitorView` | Admin |

#### Network client

`AuthClient` · `ProfileClient` · `WalletClient` · `ItemClient` · `AuctionClient` · `BidClient` · `AdminClient` · `GeminiVoiceServiceClient` · `ServerConnection`

---

## 5. Sơ đồ phân owner `ActionType` (đầy đủ theo enum code)

```text
                    ActionType (Người 4 khai báo enum)
┌──────────────────┬──────────────────┬──────────────────┬──────────────────┐
│     Người 1      │     Người 2      │     Người 3      │     Người 4      │
├──────────────────┼──────────────────┼──────────────────┼──────────────────┤
│ PING             │ CREATE_ITEM      │ CREATE_AUCTION   │ GET_ALL_USERS    │
│ LOGIN            │ UPDATE_ITEM      │ START_AUCTION    │ DELETE_USER      │
│ REGISTER         │ DELETE_ITEM      │ GET_AUCTIONS     │ UPDATE_ROLE      │
│ LOGOUT           │ GET_MY_ITEMS     │ GET_AUCTION_…    │ UPDATE_USER_…    │
│ GET_PROFILE      │ GET_ITEM_AUCTION │ SELLER_CANCEL_…  │ ADMIN_CANCEL_…   │
│ UPDATE_PROFILE   │   _HISTORY       │ PLACE_BID        │ GET_FINANCIAL_…  │
│ GET_WALLET       │ RESTOCK_ITEM     │ GET_BID_HISTORY  │ GET_GLOBAL_TX    │
│ DEPOSIT          │ WITHDRAW_ITEM    │ SUBSCRIBE        │ SUBSCRIBE_MONITOR│
│ WITHDRAW         │ GET_ITEM_STOCK_… │ UNSUBSCRIBE      │ UNSUBSCRIBE_MON. │
│ GET_MY_TX        │ GET_ITEMS_FOR_…  │ SET_AUTO_BID     │                  │
│                  │ UPDATE_ITEM_APP… │ CANCEL_AUTO_BID  │                  │
│                  │ GET/UPDATE_ITEM  │ CHECK_AUTO_BID   │                  │
│                  │   _APPROVAL_SET. │ PAY_AUCTION      │                  │
│                  │                  │ GET_MY_PENDING…  │                  │
│                  │                  │ REQUEST_DELIVERY │                  │
└──────────────────┴──────────────────┴──────────────────┴──────────────────┘
```

---

## 6. Luồng nghiệp vụ mẫu (ai chạm đoạn nào)

### 6.1 Seller đăng SP → Admin duyệt → Tạo phiên → Bidder thắng → Thanh toán

```mermaid
sequenceDiagram
  participant UI as UI (P4)
  participant P2 as Item/Stock (P2)
  participant P3 as Auction/Bid (P3)
  participant P1 as Auth/Wallet (P1)

  UI->>P2: CREATE_ITEM
  UI->>P2: UPDATE_ITEM_APPROVAL_STATUS (Admin)
  UI->>P3: CREATE_AUCTION (trừ kho P2)
  UI->>P3: START_AUCTION / PLACE_BID
  P3->>P1: HOLD cọc ví
  P3-->>UI: Push BID_UPDATE / AUCTION_ENDED
  UI->>P3: PAY_AUCTION
  P3->>P1: PAYMENT / REFUND cọc
```

### 6.2 Đăng nhập cùng username khác role

1. **P4** UI: chọn role trên `LoginView`.
2. **P1** server: `LOGIN` với `username + role` → tìm `username#ROLE` (`AccountKeys`).
3. **P4** Dashboard điều hướng theo `UserRole`.

---

## 7. File / thư mục “dùng chung” (cần thống nhất trước khi sửa)

| Thành phần | Owner đề xuất | Ghi chú |
|------------|---------------|---------|
| `auction-protocol` envelope | **Người 4** | Domain DTO vẫn theo P1–P3 |
| `RequestRouter` / `AuctionServer` / `ClientHandler` | **Người 4** lead + P1–P3 gắn nhánh | Không đụng handler người khác lung tung |
| `pom.xml` / CI | **Người 4** / nhóm | |
| `docs/` | Cả nhóm | Cập nhật khi đổi phân công |

---

## 8. Quy tắc tránh đụng độ (rút gọn)

1. **1 chức năng / 1 cụm file** — interface + impl cùng owner.
2. P2–P3 **chỉ gọi** repository của P1, không tự viết I/O.
3. P4 **chỉ gọi** API qua `network/` + protocol; không sửa `repository/`.
4. Đổi DTO/ActionType → cập nhật [`PROTOCOL_SPLIT.md`](./PROTOCOL_SPLIT.md) + báo owner domain.
5. PR đụng file người khác → xin phép / tách ticket.

---

## 9. Checklist nộp giảng viên

- [x] Có sơ đồ kiến trúc Client–Protocol–Server  
- [x] Có bảng 4 người + domain  
- [x] Có ma trận chức năng × owner  
- [x] Có liệt kê đủ `ActionType` theo người  
- [x] Có liệt kê màn UI (P4)  
- [x] Có luồng nghiệp vụ mẫu (đăng SP → đấu → thanh toán)  
- [x] Có quy tắc tránh conflict  

*Cập nhật khi nhóm đổi phân công — giữ đồng bộ với `ROLES.md` và code thật.*
