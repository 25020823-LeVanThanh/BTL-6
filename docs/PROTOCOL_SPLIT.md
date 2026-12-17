# Protocol chung & chia việc (BTL-6) — khóa theo code thật

> Tài liệu gửi cả nhóm. **Nguồn sự thật = `auction-client` (`network/*` + UI/test gọi DTO) ∪ file đã có trong `auction-protocol`.**  
> Cấm dùng dấu `…` / “và các field khác”. Thiếu method trên DTO mà client đang gọi = **bug chia việc**, phải sửa doc **và** code owner trước khi merge.

Tham chiếu: [`ROLES.md`](../ROLES.md) · `docs/Hướng dẫn BTL LTNC-2026.pdf` · client `auction-client/.../network/*`

---

## 0. Quy tắc chống lệch hợp đồng (bắt buộc)

1. **Client gọi method nào → owner DTO phải có method đó** (getter/setter/ctor đúng tên). Không “làm gần đúng”.
2. Mọi **request DTO** đưa vào `Request.fromDto(...)` phải `implements ValidatableDTO` và có `validate()`.  
   Chữ ký thật: `Request.fromDto(ActionType action, ValidatableDTO dto, String token)` — **không** phải `Object`.
3. Trước khi đánh dấu “xong protocol”, owner **grep** trong `auction-client`:

   ```bash
   rg "YourDTO\\.|YourDTO::" auction-client -g '*.java'
   ```

   Mọi `.getX` / `.setX` / `::getX` / `new YourDTO(...)` phải khớp class của mình.
4. Đổi tên / bỏ field sau khi merge → PR riêng + báo cả nhóm + cập nhật **file này**.
5. Người A **không** được “vá tạm” DTO của người B trong PR domain của A; thiếu field → ticket cho owner B (trừ hotfix nhóm đồng ý).

### Lỗi đã xảy ra (bài học)

| Client gọi | DTO owner | Doc cũ | Hệ quả |
|------------|-----------|--------|--------|
| `TransactionDTO.getDescription()` / `getCreatedAt()` | Người 1 | Chỉ liệt kê `timestamp` + `…` | P4 UI đỏ, không compile |
| `AuthClient.register` → `LoginRequestDTO.setFullName/setEmail/setRole` | Người 1 + Người 4 | Nhầm hàng `RegisterRequestDTO` thành `LoginRequestDTO` | Lệch class / thiếu setter |

---

## Bản đồ nhanh

| Người | Domain | Protocol | Ưu tiên domain còn thiếu |
|:-----:|--------|----------|---------------------------|
| **1** | Auth / User / Wallet / JSON | DTO auth·user·wallet·transaction + enum liên quan | `*RepositoryImpl` + `@Service` + handler auth/wallet |
| **2** | Item / Catalog / Duyệt SP | DTO item·approval + enum item | **`ItemFactory`** + `setId` / PENDING |
| **3** | Auction / Bid / Anti-sniping | DTO auction·bid·push (+ nested PushEvents auction) | **Push `AUCTION_EXTENDED`** + Observer→socket |
| **4** | Envelope / Admin hệ thống / đóng gói | `Request`/`Response`/`PushMessage`/`ActionType` + admin DTO | Socket router + README + CI; **sửa client lệch DTO** |

```text
┌─────────────┐     JSON socket :3307      ┌──────────────────────────┐
│ auction-    │  Request / Response / Push │ auction-server           │
│ client      │ ─────────────────────────► │ RequestRouter → handlers │
│ (*Client)   │ ◄───────────────────────── │ (P1/P2/P3) + data JSON   │
└─────────────┘     PushMessage            └──────────────────────────┘
         ▲                                            ▲
         └──────── auction-protocol (DTO chung) ──────┘
```

---

## 1. Envelope dùng chung — **Người 4** (không ai khác sửa trừ khi báo nhóm)

| File | API / field khóa |
|------|------------------|
| `Request.java` | `action`, `data`, `token` · `fromDto(ActionType, ValidatableDTO, String)` · `getDataAs` · `getDataString` · `getDataInt` · `toJson` |
| `Response.java` | `type`, `status`, `event`, `message`, `data` · `ok` / `error` / `unauthorized` / `push` · `getDataAs` · `getDataListAs` · `toJson` |
| `PushMessage.java` | `type`, `pushType`, `data` · `getDataAs` · `toJson` |
| `ActionType.java` | Enum **đủ** §2 — chỉ Người 4 commit thêm constant |
| `PushActionType.java` | §1 bảng push |
| `MessageSerializer.java` | serialize/deserialize wire |
| `dto/ValidatableDTO.java` | `void validate()` |
| `util/NetworkGson.java` | `create()` — `LocalDateTime` ISO-8601 |
| `util/LocalDateTimeAdapter.java` | adapter Gson |

### Hằng số wire

| Tên | Giá trị |
|-----|---------|
| `status` OK | `"OK"` |
| `status` lỗi | `"ERROR"` / `"UNAUTHORIZED"` |
| Host / Port | `localhost` / **`3307`** |

### `PushActionType`

| Enum | Ai phát (server) | Ai lắng nghe (client) | Payload |
|------|------------------|------------------------|---------|
| `BID_UPDATE` | Người 3 | Bidding / AuctionDetail | `PushEvents.BidUpdatePush` |
| `AUCTION_EXTENDED` | Người 3 | BiddingController / AuctionDetail | `PushEvents.AuctionExtendedPush` |
| `AUCTION_STARTED` | Người 3 | AuctionDetail | `PushEvents.AuctionStartedPush` |
| `AUCTION_ENDED` | Người 3 | Bidding / Detail | `PushEvents.AuctionEndedPush` |
| `AUCTION_CANCELED` | Người 3 | Bidding / Detail | `PushEvents.AuctionCanceledPush` |
| `SYSTEM_MONITOR_UPDATED` | Người 4 | AdminSystemMonitor | `PushEvents.SystemMonitorUpdatedPush` |

---

## 2. `ActionType` — phân owner handler (Người 4 khai báo đủ trong enum)

### Người 1 — Auth / User / Wallet

`LOGIN` · `REGISTER` · `LOGOUT` · `GET_PROFILE` · `UPDATE_PROFILE` · `GET_WALLET` · `DEPOSIT` · `WITHDRAW` · `GET_MY_TRANSACTIONS` · `PING`

### Người 2 — Item / Duyệt sản phẩm

`CREATE_ITEM` · `GET_MY_ITEMS` · `DELETE_ITEM` · `GET_ITEM_AUCTION_HISTORY` · `GET_ITEMS_FOR_APPROVAL` · `UPDATE_ITEM_APPROVAL_STATUS` · `GET_ITEM_APPROVAL_SETTINGS` · `UPDATE_ITEM_APPROVAL_SETTINGS`

### Người 3 — Auction / Bid / Payment phiên

`CREATE_AUCTION` · `START_AUCTION` · `GET_AUCTIONS` · `GET_AUCTION_DETAIL` · `PAY_AUCTION` · `GET_MY_PENDING_PAYMENTS` · `SUBSCRIBE` · `UNSUBSCRIBE` · `PLACE_BID` · `GET_BID_HISTORY` · `SET_AUTO_BID` · `CANCEL_AUTO_BID` · `CHECK_AUTO_BID`

### Người 4 — Admin hệ thống

`GET_ALL_USERS` · `UPDATE_USER_STATUS` · `ADMIN_CANCEL_AUCTION` · `GET_FINANCIAL_SUMMARY` · `GET_GLOBAL_TRANSACTIONS` · `SUBSCRIBE_SYSTEM_MONITOR` · `UNSUBSCRIBE_SYSTEM_MONITOR`

### Có trong enum, client **chưa** gọi (giữ trong enum; không bắt UI)

`UPDATE_ITEM` · `DELETE_USER` · `UPDATE_ROLE`

---

## 3. Cây file protocol (ai làm file nào)

```text
auction-protocol/src/main/java/com/auctionuet/protocol/
│
├── Request.java / Response.java / PushMessage.java     ──► Người 4
├── ActionType.java / PushActionType.java               ──► Người 4
├── MessageSerializer.java · dto/ValidatableDTO.java    ──► Người 4
├── util/NetworkGson.java · LocalDateTimeAdapter.java   ──► Người 4
│
├── enums/
│   ├── UserRole · AccountStatus · TransactionType      ──► Người 1
│   ├── ItemType · ItemCondition · ItemApprovalStatus · ProductStatus ──► Người 2
│   └── AuctionStatus · BidType · AutoBidStatus         ──► Người 3
│
├── dto/request/
│   ├── auth/LoginRequestDTO · RegisterRequestDTO       ──► Người 1
│   ├── user/UpdateProfileRequestDTO                    ──► Người 1
│   ├── wallet/AmountRequestDTO                         ──► Người 1
│   ├── item/CreateItemRequestDTO · ItemIdRequestDTO    ──► Người 2
│   ├── admin/UpdateItemApprovalSettingsRequestDTO      ──► Người 2
│   ├── admin/UpdateItemApprovalStatusRequestDTO        ──► Người 2
│   ├── auction/CreateAuctionRequestDTO · AuctionIdRequestDTO ──► Người 3
│   ├── bid/PlaceBidRequestDTO · SetAutoBidRequestDTO · AuctionIdRequestDTO ──► Người 3
│   └── admin/GetAllUsers* · UpdateUserStatus* · AdminCancel* · GetGlobalTransactions* ──► Người 4
│
├── dto/response/
│   ├── auth/LoginResponseDTO · user/UserDTO            ──► Người 1
│   ├── wallet/WalletResponseDTO · transaction/TransactionDTO ──► Người 1
│   ├── item/ItemDTO · admin/ItemApprovalSettingsDTO    ──► Người 2
│   ├── auction/AuctionDTO · bid/BidDTO · AutoBidConfigDTO ──► Người 3
│   └── admin/AdminUserDTO · FinancialSummaryDTO · SystemMonitorDTO ──► Người 4
│
└── dto/push/PushEvents.java
        AuctionStarted · BidUpdate · AuctionExtended · Ended · Canceled ──► Người 3
        SystemMonitorUpdatedPush                                        ──► Người 4
```

**Lưu ý:** có **hai** class khác package cùng tên `AuctionIdRequestDTO` (`request.auction` và `request.bid`) — giữ tách theo client import; không gộp một class.

---

## 4. Hợp đồng field / method (khóa cứng — khớp client)

Kiểu ghi: `field: Type` · method client cần liệt kê rõ. Mọi request DTO: **`implements ValidatableDTO`**.

### 4.1 Người 1 — Auth / User / Wallet / Transaction

#### Enum

| Class | Constants |
|-------|-----------|
| `UserRole` | `ADMIN`, `SELLER`, `BIDDER` |
| `AccountStatus` | `ACTIVE`, `BLOCKED` |
| `TransactionType` | `DEPOSIT`, `WITHDRAW`, `HOLD`, `REFUND`, `PAYMENT` |

#### Request

| Class | Fields | Method bắt buộc (ngoài get/set field) |
|-------|--------|----------------------------------------|
| `LoginRequestDTO` | `username: String`, `password: String`, `role: String` (BIDDER/SELLER/ADMIN) | `validate()` · **chỉ** dùng cho `LOGIN` · cùng username khác role = tài khoản khác |
| `RegisterRequestDTO` | `username: String`, `password: String`, `fullName: String`, `email: String`, `role: String` | `validate()` · `setRole(String)` và/hoặc `setRole(UserRole)` · **bắt buộc dùng cho `REGISTER`** |
| `UpdateProfileRequestDTO` | `username: String`, `currentPassword: String`, `newPassword: String`, `fullName: String`, `email: String` | `validate()` · client đang `setUsername` / `setCurrentPassword` / `setNewPassword` |
| `AmountRequestDTO` | `amount: double` | `validate()` · `setAmount` / `getAmount` |

#### Response

| Class | Fields | Method client / test đang gọi |
|-------|--------|-------------------------------|
| `LoginResponseDTO` | `token: String`, `user: UserDTO`, `mustChangePassword: boolean` | `getToken()`, `getUser()`, `isMustChangePassword()` |
| `UserDTO` | `id: String`, `username: String`, `fullName: String`, `email: String`, `role: UserRole` | `getId`, `getUsername`, `getFullName`, `getEmail`, `getRole` (+ setters) · **ctor 5-arg** `(id, username, fullName, email, role)` · **ctor 3-arg** `(id, username, role)` dùng trong test client |
| `WalletResponseDTO` | `balance: double`, `frozenBalance: double`, `totalBalance: double` | `getBalance()`, `getFrozenBalance()`, `getTotalBalance()` |
| `TransactionDTO` | `id: String`, `userId: String`, `auctionId: String`, `amount: double`, `type: TransactionType`, `timestamp: LocalDateTime`, **`createdAt: LocalDateTime`**, `usernameSnapshot: String`, **`description: String`** | Bắt buộc: `getAmount`, `getAuctionId`, `getType`, `getUsernameSnapshot`, **`getCreatedAt`**, **`getDescription`** (+ get/set các field còn lại). `createdAt` và `timestamp` có thể cùng giá trị khi map từ server, nhưng **cả hai getter phải tồn tại** nếu giữ cả hai field — hoặc chỉ giữ `createdAt` và bỏ `timestamp` **sau khi** đổi mọi chỗ; hiện client **không** gọi `getTimestamp`, chỉ `getCreatedAt`. |

#### Việc Người 4 (client) phải sửa cho khớp Người 1

- [x] `AuthClient.register`: đổi sang `RegisterRequestDTO` (không nhồi `fullName`/`email`/`role` vào `LoginRequestDTO`).

#### Checklist grep Người 1

```bash
rg "TransactionDTO\\.(get|set)|TransactionDTO::" auction-client -g '*.java'
rg "LoginResponseDTO\\.|WalletResponseDTO\\.|UserDTO\\(|RegisterRequestDTO|LoginRequestDTO" auction-client -g '*.java'
```

---

### 4.2 Người 2 — Item / duyệt

#### Enum

| Class | Constants |
|-------|-----------|
| `ItemType` | `ELECTRONICS`, `ART`, `VEHICLE` |
| `ItemCondition` | `NEW`, `LIKE_NEW`, `GOOD`, `FAIR`, `POOR` |
| `ItemApprovalStatus` | `PENDING`, `APPROVED`, `REJECTED` |
| `ProductStatus` | `PENDING`, `ACTIVE`, `SOLD`, `CANCELLED` |

#### Request

| Class | Fields | Method |
|-------|--------|--------|
| `CreateItemRequestDTO` | `type: ItemType`, `name: String`, `description: String`, `startingPrice: double`, `condition: ItemCondition`, `imageUrl: String`, `extraFields: Map<String,Object>` | `implements ValidatableDTO` · mọi `set*` tương ứng (CreateItemController) |
| `ItemIdRequestDTO` | `itemId: String` | `setItemId` / `getItemId` · `validate()` |
| `UpdateItemApprovalSettingsRequestDTO` | `enabled: Boolean` | đã có · `validate()` |
| `UpdateItemApprovalStatusRequestDTO` | `itemId: String`, `status: ItemApprovalStatus` | đã có · `validate()` |

#### Response

| Class | Fields | Method client gọi |
|-------|--------|-------------------|
| `ItemDTO` | `id: String`, `name: String`, `description: String`, `startingPrice: double`, `type: ItemType`, `condition: ItemCondition`, `imageUrl: String`, `extraFields: Map<String,Object>`, `approvalStatus: ItemApprovalStatus`, `createdAt: LocalDateTime`, `seller: UserDTO` | `getId`, `getName`, `getDescription`, `getStartingPrice`, `getType`, `getCondition`, `getImageUrl`, `getExtraFields`, `getApprovalStatus`, `getCreatedAt`, `getSeller` · **ctor test:** `(id, name, description, startingPrice, type, seller, imageUrl, condition, extraFields)` |
| `ItemApprovalSettingsDTO` | `enabled: boolean` | `isEnabled()` |

#### `extraFields` keys khóa cứng

| Type | Keys |
|------|------|
| `ELECTRONICS` | `brand`, `warrantyMonths` |
| `ART` | `artist`, `yearCreated`, `medium` |
| `VEHICLE` | `brand`, `manufactureYear`, `odo` |

Người 4 UI (`CreateItemController`) gửi đúng key bảng trên. Người 2 model `Art` phải có `medium`.

---

### 4.3 Người 3 — Auction / Bid / Push (trừ SystemMonitor)

#### Enum

| Class | Constants |
|-------|-----------|
| `AuctionStatus` | `OPEN`, `RUNNING`, `FINISHED`, `WAITING_PAYMENT`, `PAID`, `CANCELED` |
| `BidType` | `MANUAL`, `AUTO` |
| `AutoBidStatus` | `PROTECTING`, `ACTIVE`, `INEFFECTIVE` |

#### Request

| Class | Fields | Method |
|-------|--------|--------|
| `CreateAuctionRequestDTO` | `itemId: String`, `startTime: LocalDateTime`, `endTime: LocalDateTime`, `title: String`, `description: String`, `antiSnipingWindowSeconds: int`, `antiSnipingExtensionSeconds: int`, `depositAmount: double`, `bidIncrement: double`, `quantity: int` | đã có đủ + `validate()` (`bidIncrement` > 0) |
| `request.auction.AuctionIdRequestDTO` | `auctionId: String` | `setAuctionId` · `validate()` |
| `request.bid.AuctionIdRequestDTO` | `auctionId: String` | `setAuctionId` · `validate()` |
| `PlaceBidRequestDTO` | `auctionId: String`, `amount: double` | `setAuctionId`, `setAmount` · `validate()` |
| `SetAutoBidRequestDTO` | `auctionId: String`, `maxBid: double`, `increment: double` | `setAuctionId`, `setMaxBid`, `setIncrement` · `validate()` |

#### Response

| Class | Fields | Method client / test gọi |
|-------|--------|---------------------------|
| `AuctionDTO` | `id: String`, `title: String`, `description: String`, `status: AuctionStatus`, `startTime: LocalDateTime`, `endTime: LocalDateTime`, `currentPrice: double`, `startingPrice: double`, `bidIncrement: double`, `depositAmount: double`, `paymentDeadlineAt: LocalDateTime`, `paidAt: LocalDateTime`, `canceledReason: String`, `canceledByUserId: String`, `canceledAt: LocalDateTime`, `currentUserDeposited: boolean`, `antiSnipingWindowSeconds: int`, `antiSnipingExtensionSeconds: int`, `quantity: int`, `seller: UserDTO`, `winner: UserDTO`, `item: ItemDTO`, `currentHighestBid: BidDTO` | `getId`, `getTitle`, `getDescription`, `getStatus`, `getStartTime`, `getEndTime`, `getCurrentPrice`, `getStartingPrice`, `getBidIncrement`, `getDepositAmount`, `getPaymentDeadlineAt`, `getPaidAt`, `getCanceledReason`, `getCanceledByUserId`, `getCanceledAt`, **`isCurrentUserDeposited`**, `getAntiSnipingWindowSeconds`, `getAntiSnipingExtensionSeconds`, `getQuantity`, `getSeller`, `getWinner`, `getItem`, `getCurrentHighestBid` · ctor đủ field khớp `PaymentControllerTest` / overload ngắn khớp `AuctionViewFilterTest` |
| `BidDTO` | `id: String`, `auctionId: String`, `amount: double`, `timestamp: LocalDateTime`, `bidder: UserDTO`, `bidType: BidType` | `getAmount`, `getBidder`, `getTimestamp`, `getBidType` (+ get id/auctionId) |
| `AutoBidConfigDTO` | `status: AutoBidStatus`, `maxBid: double`, `increment: double`, `protectedUntil: double` | `getStatus()`, `getMaxBid()`, `getIncrement()`, `getProtectedUntil()` |

#### `PushEvents` nested (Người 3)

| Nested class | Fields | Getter client dùng |
|--------------|--------|---------------------|
| `AuctionStartedPush` | `auctionId`, `startTime`, `endTime`, `message` | `getAuctionId` (và các getter field) |
| `BidUpdatePush` | `auctionId`, `bid: BidDTO` | `getAuctionId`, `getBid` |
| `AuctionExtendedPush` | `auctionId`, `newEndTime: LocalDateTime`, `extensionSeconds: int` | `getAuctionId`, `getNewEndTime`, `getExtensionSeconds` |
| `AuctionEndedPush` | `auctionId`, `winner: UserDTO`, `finalPrice: double`, `message` | `getAuctionId`, `getWinner`, `getFinalPrice` |
| `AuctionCanceledPush` | `auctionId`, `reason`, `canceledAt`, `message` | `getAuctionId`, `getReason` |

`BidUpdatePush` phụ thuộc `BidDTO` — **không** được merge push khi `BidDTO` còn thiếu file.

---

### 4.4 Người 4 — Admin hệ thống + SystemMonitor push

#### Request (đã có — giữ đúng field)

| Class | Fields |
|-------|--------|
| `GetAllUsersRequestDTO` | `usernameQuery: String`, `role: UserRole`, `status: AccountStatus` |
| `UpdateUserStatusRequestDTO` | `userId: String`, `status: AccountStatus` |
| `AdminCancelAuctionRequestDTO` | `auctionId: String`, `reason: String` |
| `GetGlobalTransactionsRequestDTO` | `userId: String`, `type: TransactionType` |

#### Response (đã có)

| Class | Fields | Method |
|-------|--------|--------|
| `AdminUserDTO` | `id`, `username`, `role: UserRole`, `status: AccountStatus` | `getId`, `getUsername`, `getRole`, `getStatus` |
| `FinancialSummaryDTO` | `availableBalanceTotal: double`, `frozenBalanceTotal: double`, `penaltyRevenueTotal: double` | `getAvailableBalanceTotal`, `getFrozenBalanceTotal`, `getPenaltyRevenueTotal` |
| `SystemMonitorDTO` | `activeConnectionCount: int`, `liveAuctionCount: int`, `sequence: long`, `capturedAt: LocalDateTime` | đúng 4 getter |

#### Push (Người 4)

| Nested | Fields | Getter |
|--------|--------|--------|
| `SystemMonitorUpdatedPush` | `activeConnectionCount`, `liveAuctionCount`, `sequence`, `capturedAt` | đủ 4 getter (AdminSystemMonitor) |

---

## 5. Bảng GAP (cập nhật theo code hiện tại)

| # | Trạng thái | Owner | Việc còn lại |
|---|------------|-------|----------------|
| G1 | OPEN | **P1** | `TransactionDTO` vẫn thiếu `getDescription` / `getCreatedAt`. Client giữ nguyên lời gọi. Người 1 thêm getter sau. |
| G2 | DONE | **P4** | `AuthClient.register` dùng `RegisterRequestDTO`. |
| G3 | DONE | **P1** | `LoginRequestDTO`, `UpdateProfileRequestDTO`, `AmountRequestDTO` đã `implements ValidatableDTO`. |
| G4 | PARTIAL | **P1** | Đã có `LoginResponseDTO` và `WalletResponseDTO`. Ví chưa có `getTotalBalance()`. Client giữ lời gọi đó. |
| G5 | DONE | **P2** | Đã có `ItemDTO`, `CreateItemRequestDTO`, `ItemIdRequestDTO`. |
| G6 | DONE | **P3** | Đã có `AuctionDTO`, `BidDTO`, `AutoBidConfigDTO`, hai `AuctionIdRequestDTO`, `PlaceBidRequestDTO`, `SetAutoBidRequestDTO`. |
| G7 | OPEN | **P1** | `UserDTO` chưa có ctor 3-arg `(id, username, role)`. Test client giữ lời gọi đó. |
| G8 | DONE | **P3** | `BidDTO` đã có; `PushEvents.BidUpdatePush` import được. |

Việc P4 đã đóng thêm, không nằm trong bảng cũ:

- Không tạo `MockDataUtil`. `ROLES.md` không còn giao file đó.
- `ServerApp` và `AuctionServer.main` cùng boot Spring. Socket 3307 (`SocketLifecycle`) và `AuctionTimerTask` dùng chung bean. Test envelope vẫn gọi `AuctionServer.open(port)` với graph riêng, không đụng timer.
- `GET_FINANCIAL_SUMMARY`: số khả dụng = tổng `wallet.balance`; đóng băng = tổng `depositAmount` của cọc `WalletService.hasHold` trên phiên `OPEN`/`RUNNING`; phạt = tổng giao dịch `FORFEIT` / `PENALTY` / `AUCTION_DEPOSIT_FORFEIT`. Ba số không còn hằng `0`. Ví hiện chưa ghi loại phạt nên doanh thu phạt = 0 cho đến khi có dòng đó.

---

## 6. Việc từng người (protocol + domain)

### Người 1 — Auth / lưu dữ liệu

**Protocol**
- [ ] Đủ enum + DTO §4.1 (gồm `description`/`createdAt` trên `TransactionDTO`, `LoginResponseDTO.mustChangePassword`)
- [ ] Mọi request DTO của mình `implements ValidatableDTO`
- [ ] Đóng G1, G3, G4, G7

**Domain (`ROLES.md`)**
- [ ] 5 `*RepositoryImpl` JSON + `auction-server/data/`
- [ ] `@Service` / `@Repository`
- [ ] `register` tạo `Bidder` / `Seller` / `Admin` theo role
- [ ] Handler socket: `LOGIN` … `GET_MY_TRANSACTIONS`

**Done:** Đăng ký/đăng nhập/ví qua socket; client compile với `TransactionDTO`/`LoginResponseDTO`/`WalletResponseDTO`.

---



### Người 2 — Catalog / Item

**Protocol**
- [x] Đủ §4.2 — đóng G5
- [x] `CreateItemRequestDTO` / `ItemIdRequestDTO` là `ValidatableDTO`

**Domain**
- [x] `ItemFactory` · `Art.medium` · `Product.setId` · create → `PENDING` khi bật xét duyệt
- [x] Handler item + approval; `extraFields` 1–1 bảng §4.2
- [x] Gắn đầy đủ 8 Action của Người 2 vào `RequestRouter`
- [x] Admin duyệt, từ chối và bật/tắt chế độ xét duyệt vật phẩm
- [x] Kiểm tra quyền người dùng và trạng thái hoạt động của tài khoản
- [x] Chuẩn hóa phản hồi `UNAUTHORIZED` cho lỗi bảo mật của các Action vật phẩm
- [x] Kiểm tra quyền Admin tại `AdminProductController`
- [x] Khởi tạo các danh mục mặc định khi Server khởi động
- [x] Sử dụng chung `ItemMapper` khi chuyển đổi vật phẩm và dữ liệu phiên đấu giá
- [x] Unit Test và Integration Socket Test cho các chức năng quản lý vật phẩm
- [x] Integration Socket Test chạy mặc định với dữ liệu thử nghiệm được cách ly
- [x] Kiểm thử lịch sử đấu giá khi vật phẩm đã có phiên đấu giá
- [x] Lưu và khôi phục cài đặt xét duyệt bằng Preferences.
- [x] Kiểm thử duy trì cài đặt xét duyệt qua các lần khởi động lại tiến trình Server.

**Lưu ý thiết kế**
- `itemApprovalEnabled` được lưu trong RAM bằng `volatile boolean` và lưu bền vững bằng `java.util.prefs.Preferences`.
- Bật xét duyệt: `ProductStatus.PENDING` + `ItemApprovalStatus.PENDING`.
- Tắt xét duyệt: `ProductStatus.ACTIVE` + `ItemApprovalStatus.APPROVED`.
- Server đọc lại cài đặt đã lưu khi khởi động; mặc định bật xét duyệt nếu chưa có giá trị được lưu.
- Sử dụng `synchronized` để tránh các luồng cập nhật cài đặt đồng thời trên cùng Service.
- Chỉ cập nhật giá trị trong RAM sau khi lưu cài đặt thành công.
- Không bổ sung Repository lưu cài đặt xét duyệt; giữ nguyên phạm vi phân công Người 1.
- Cài đặt được lưu theo tài khoản hệ điều hành trên máy chạy Server.

**Done:** Đã kiểm thử thành công luồng tạo item theo type, admin duyệt, truy xuất lịch sử đấu giá và duy trì cài đặt xét duyệt qua các lần khởi động lại tiến trình Server thử nghiệm.

**Chờ tích hợp:** Xác nhận UI extraFields và khả năng biên dịch toàn bộ Client sau khi xử lý các lỗi Wallet/TransactionDTO.

---



### Người 3 — Engine + anti-sniping

**Protocol**
- [x] Đủ §4.3 — đóng G6, G8
- [x] `PushEvents` nested auction/bid đủ getter bảng §4.3

**Domain**
- [x] Extend `endTime` → publish `AUCTION_EXTENDED` + `AuctionExtendedPush`
- [x] Observer → `BID_UPDATE` / `AUCTION_STARTED` / `ENDED` / `CANCELED`
- [x] Handler `CREATE_AUCTION` (2 field anti-sniping), `PLACE_BID`, `SUBSCRIBE`, payment, auto-bid

**Done:** Bid cuối cửa sổ → client subscribed nhận `AUCTION_EXTENDED`; realtime không chỉ console.

---

### Người 4 — Envelope / Admin / đóng gói / client khớp protocol

**Protocol**
- [x] Envelope §1 giữ ổn định
- [x] Admin DTO §4.4
- [x] Đóng G2 (`AuthClient.register` → `RegisterRequestDTO`)

**Domain**
- [x] `AuctionServer` · `ClientHandler` · `RequestRouter`
- [x] Một entry: `ServerApp` mở socket và timer trên cùng bean
- [x] `GET_FINANCIAL_SUMMARY` tính available / frozen / penalty
- [x] README + CI + smoke test envelope
- [x] Bỏ `MockDataUtil`

**Done:** Client connect `:3307`. G1, G4 (`getTotalBalance`) và G7 để người 1 thêm DTO; client không đổi lời gọi.

---

## 7. Lịch làm việc chung

| Mốc | Việc | Ai |
|-----|------|-----|
| **Ngày 1** | Envelope + `ActionType` + `NetworkGson` đã merge | Người 4 |
| **Ngày 1–2** | Đóng bảng GAP §5 + DTO đủ field §4 | P1–P3 (+ P4 sửa AuthClient) |
| **Ngày 2–3** | Repo JSON · ItemFactory · Anti-sniping push · Socket router | P1 · P2 · P3 · P4 |
| **Ngày 3–4** | Nối handler + test 2 client (bid + extend) | Cả nhóm |
| **Ngày 4** | README + CI + checklist demo | Người 4 lead |

---

## 8. Quy tắc tránh đụng độ

1. Chỉ sửa file trong ô của mình (§3 + §6), trừ GAP được gán rõ.
2. `ActionType` + envelope = **chỉ Người 4**.
3. Model server theo `ROLES.md` — protocol chỉ wire DTO; map model→DTO cạnh handler.
4. Branch gợi ý: `p1/protocol-auth` · `p2/item-factory` · `p3/anti-sniping-push` · `p4/envelope-socket`.
5. **Definition of Done protocol:** `mvn -pl auction-protocol,auction-client -am compile` xanh với DTO mình sở hữu.

---

## 9. Checklist gửi chat nhóm

```text
P1: TransactionDTO(+description, createdAt) · LoginResponseDTO(+mustChangePassword)
    · WalletResponseDTO · ValidatableDTO mọi request auth/wallet · ctor UserDTO 3-arg
P2: ItemDTO · CreateItemRequestDTO · ItemIdRequestDTO · extraFields keys khóa · ItemFactory
P3: AuctionDTO (đủ field client) · BidDTO · AutoBidConfigDTO · PlaceBid/SetAutoBid/AuctionId*
    · PushEvents auction · AUCTION_EXTENDED
P4: Envelope ổn · AuthClient.register → RegisterRequestDTO · một entry ServerApp (socket+timer)
    · financial summary tính từ ví/cọc/phạt · không MockDataUtil
Cấm: doc dùng "…" ; cấm client gọi getter chưa có trong §4
```

---

## 10. Liên kết nội bộ

| File | Vai trò |
|------|---------|
| [`ROLES.md`](../ROLES.md) | Phân công file domain server/client |
| `docs/Hướng dẫn BTL LTNC-2026.pdf` | Rubric / timeline |
| `docs/2026-BTL.pdf` | Đề chức năng + pattern |
| Client `*Client.java` + UI/test | **Nguồn sự thật** tên `ActionType` / getter DTO |
| File này | Hợp đồng field/method — cập nhật khi đóng GAP |
