# Class Diagram — BTL-6 (bản gộp)

Sơ đồ lớp **một bản** theo repo hiện tại (`auction-server` domain + service + network; `auction-protocol` enum dùng chung).  
Mũi tên nét đứt (`..>`) = liên kết qua id `String`, không giữ object.

> Mermaid luôn vẽ 3 khung (tên / attribute / method). Ô trống trước đây là vì lúc gộp chỉ ghi tên class để sơ đồ gọn — **không phải class rỗng trong code**. Bản này đã điền method/field chính cho service, repository và tầng socket.

```mermaid
classDiagram
    direction TB

    %% ========== DOMAIN: User ==========
    class User {
        #String id
        #String fullName
        #String email
        #Role role
        #Account account
        #Wallet wallet
    }
    class Admin
    class Bidder {
        -String shippingAddress
    }
    class Seller {
        -String bankAccountNumber
    }
    class Account {
        -String username
        -String passwordHash
        -boolean active
    }
    class Wallet {
        -String walletId
        -double balance
    }
    class Session {
        -String token
        -String userId
        -LocalDateTime createdAt
        -LocalDateTime expiresAt
        +isExpired() boolean
    }
    class Role {
        <<enumeration>>
        ADMIN
        SELLER
        BIDDER
    }

    User <|-- Admin
    User <|-- Bidder
    User <|-- Seller
    User *-- Account
    User *-- Wallet
    User --> Role
    Session ..> User : userId

    %% ========== DOMAIN: Catalog ==========
    class Item {
        <<abstract>>
        -String id
        -String name
        -String description
        +getItemType()* String
    }
    class Art {
        -String artist
        -int yearCreated
        -String medium
    }
    class Electronics {
        -String brand
        -int warrantyMonths
    }
    class Vehicle {
        -String brand
        -int manufactureYear
        -double odo
    }
    class Product {
        -String id
        -Item item
        -Category category
        -User seller
        -BigDecimal startingPrice
        -ProductStatus status
        -ItemApprovalStatus approvalStatus
        -ItemCondition condition
        -String imageUrl
        -int quantity
        -LocalDateTime createdAt
    }
    class Category {
        -String id
        -String name
        -String description
    }
    class StockHistory {
        -String id
        -String productId
        -int quantity
        -String changeType
        -LocalDateTime createdAt
    }
    class ProductStatus {
        <<enumeration>>
        PENDING
        ACTIVE
        SOLD
        CANCELLED
    }

    Item <|-- Art
    Item <|-- Electronics
    Item <|-- Vehicle
    Product *-- Item
    Product --> Category
    Product --> User : seller
    Product --> ProductStatus
    StockHistory ..> Product : productId

    %% ========== DOMAIN: Auction / Bid / Tx ==========
    class Auction {
        -String id
        -String productId
        -String sellerId
        -double startingPrice
        -double currentPrice
        -double bidIncrement
        -double depositAmount
        -String currentLeaderId
        -String winnerId
        -String status
        -LocalDateTime startTime
        -LocalDateTime endTime
        -String title
        -String description
        -int antiSnipingWindowSeconds
        -int antiSnipingExtensionSeconds
        -int quantity
        -LocalDateTime paymentDeadlineAt
        -LocalDateTime paidAt
        -String deliveryRecipientName
        -String deliveryAddress
        -String deliveryPhone
        -LocalDateTime deliveredAt
        -String canceledReason
        -String canceledByUserId
        -LocalDateTime canceledAt
    }
    class LiveAuction {
        -List~Bid~ bidHistory
        -int totalBids
        +addBid(Bid)
    }
    class Bid {
        -String id
        -String auctionId
        -String bidderId
        -double amount
        -LocalDateTime timestamp
        -String bidType
    }
    class BidTransaction {
        -String id
        -String bidId
        -String userId
        -String auctionId
        -double amount
        -String type
        -LocalDateTime timestamp
    }
    class AutoBidConfig {
        -String auctionId
        -String userId
        -double maxBid
        -double increment
    }
    class AuctionManager {
        <<Singleton>>
        -Map~String,Auction~ store
        -Map~String,LiveAuction~ liveMap
        -ReentrantLock lock
        +getInstance() AuctionManager
    }

    Auction <|-- LiveAuction
    LiveAuction "1" *-- "*" Bid : bidHistory
    AuctionManager "1" o-- "*" Auction : store
    AuctionManager "1" o-- "*" LiveAuction : liveMap
    Auction ..> Product : productId
    Auction ..> User : sellerId / winnerId
    Bid ..> Auction : auctionId
    Bid ..> User : bidderId
    BidTransaction ..> Bid : bidId
    BidTransaction ..> User : userId
    BidTransaction ..> Auction : auctionId
    AutoBidConfig ..> Auction : auctionId
    AutoBidConfig ..> User : userId

    %% ========== SERVICE ==========
    class AuthService {
        <<interface>>
        +register(...) User
        +login(...) Session
        +logout(String token)
        +changePassword(...)
    }
    class UserService {
        <<interface>>
        +createUser(User) User
        +getUserById(String) Optional~User~
        +getUserByUsername(String) Optional~User~
        +getAllUsers() List~User~
        +updateUser(User) User
        +deleteUser(String)
    }
    class SessionService {
        <<interface>>
        +createSession(User) Session
        +getSessionByToken(String) Optional~Session~
        +getUserByToken(String) Optional~User~
        +isValidSession(String) boolean
        +invalidateSession(String)
    }
    class PermissionService {
        <<interface>>
        +hasRole(User, Role) boolean
        +isAdmin(User) boolean
        +canCreateProduct(User) boolean
        +canCreateAuction(User) boolean
        +canPlaceBid(User) boolean
        +checkPermission(User, Role)
    }
    class ProductService {
        <<interface>>
        +createProduct(Product) Product
        +getProductById(String) Product
        +updateProduct(...) Product
        +deleteProduct(String)
        +getAllProducts() List~Product~
        +getProductsBySellerId(String) List~Product~
        +getProductsForApproval() List~Product~
        +approveProduct(String) Product
        +rejectProduct(String) Product
        +isItemApprovalEnabled() boolean
        +setItemApprovalEnabled(boolean)
    }
    class CategoryService {
        <<interface>>
        +createCategory(Category) Category
        +getCategoryById(String) Category
        +getCategoryByName(String) Category
        +updateCategory(...) Category
        +deleteCategory(String)
        +getAllCategories() List~Category~
        +initializeDefaultCategories()
    }
    class ProductSearchService {
        <<interface>>
        +searchByName(String) List~Product~
        +searchByCategory(Category) List~Product~
        +searchByPriceRange(...) List~Product~
    }
    class StockService {
        <<interface>>
        +recordInitial(Product)
        +restock(...) Product
        +withdraw(...) Product
        +history(String) List~StockHistory~
        +requireAvailable(Product, int)
        +consume(Product, int)
        +restore(Product, int)
    }
    class AuctionService {
        <<interface>>
        +create(Auction) Auction
        +start(Auction)
        +finish(Auction)
        +cancel(Auction)
        +findById(String) Optional~Auction~
        +listAll() List~Auction~
        +getLive(String) Optional~LiveAuction~
    }
    class BidService {
        <<interface>>
        +placeBid(...) Bid
        +getBidHistory(String) List~Bid~
        +registerLive(LiveAuction)
        +unregisterLive(String)
        +setAutoBid(...)
        +cancelAutoBid(...)
    }
    class WalletService {
        <<interface>>
        +getBalance(String) double
        +deposit(String, double)
        +withdraw(String, double)
        +holdDeposit(...)
        +refundDeposit(...)
        +settlePayment(...)
        +hasHold(...) boolean
        +totalHeldDeposits() double
    }
    class TransactionService {
        <<interface>>
        +record(...) BidTransaction
        +findByUser(String) List~BidTransaction~
        +findByAuctionId(String) List~BidTransaction~
        +listAll() List~BidTransaction~
    }

    class AuthServiceImpl {
        +register(...) User
        +login(...) Session
        +logout(String)
    }
    class UserServiceImpl {
        +createUser(User) User
        +getUserById(String) Optional~User~
    }
    class SessionServiceImpl {
        -Map~String,Session~ activeSessions
        +createSession(User) Session
        +getUserByToken(String) Optional~User~
    }
    class PermissionServiceImpl {
        +isAdmin(User) boolean
        +checkPermission(User, Role)
    }
    class ProductServiceImpl {
        +createProduct(Product) Product
        +approveProduct(String) Product
    }
    class CategoryServiceImpl {
        +createCategory(Category) Category
        +getAllCategories() List~Category~
    }
    class ProductSearchServiceImpl {
        +searchByName(String) List~Product~
        +searchByCategory(Category) List~Product~
    }
    class StockServiceImpl {
        +restock(...) Product
        +withdraw(...) Product
        +consume(Product, int)
    }
    class AuctionServiceImpl {
        +create(Auction) Auction
        +start(Auction)
        +finish(Auction)
        +cancel(Auction)
    }
    class BidServiceImpl {
        -Map~String,LiveAuction~ live
        -Map~String,AutoBidConfig~ autoBids
        +placeBid(...) Bid
        +registerLive(LiveAuction)
    }
    class WalletServiceImpl {
        -Map~String,Double~ holds
        +holdDeposit(...)
        +settlePayment(...)
    }
    class TransactionServiceImpl {
        +record(...) BidTransaction
        +listAll() List~BidTransaction~
    }

    AuthService <|.. AuthServiceImpl
    UserService <|.. UserServiceImpl
    SessionService <|.. SessionServiceImpl
    PermissionService <|.. PermissionServiceImpl
    ProductService <|.. ProductServiceImpl
    CategoryService <|.. CategoryServiceImpl
    ProductSearchService <|.. ProductSearchServiceImpl
    StockService <|.. StockServiceImpl
    AuctionService <|.. AuctionServiceImpl
    BidService <|.. BidServiceImpl
    WalletService <|.. WalletServiceImpl
    TransactionService <|.. TransactionServiceImpl

    AuctionServiceImpl --> AuctionManager
    AuctionServiceImpl --> BidService
    AuctionServiceImpl --> WalletService
    AuctionServiceImpl --> AuctionRepository
    BidServiceImpl --> WalletService
    BidServiceImpl --> BidRepository
    WalletServiceImpl --> TransactionService
    WalletServiceImpl --> UserRepository
    ProductServiceImpl --> ProductRepository
    StockServiceImpl --> ProductRepository
    StockServiceImpl --> StockHistoryRepository
    TransactionServiceImpl --> TransactionRepository
    AuthServiceImpl --> UserRepository
    UserServiceImpl --> UserRepository
    SessionServiceImpl --> Session : RAM sessions
    CategoryServiceImpl --> CategoryRepository
    ProductSearchServiceImpl --> ProductRepository

    %% ========== REPOSITORY ==========
    class UserRepository {
        <<interface>>
        +save(User) User
        +findById(String) Optional~User~
        +findByUsername(String) Optional~User~
        +findAll() List~User~
        +deleteById(String)
    }
    class ProductRepository {
        <<interface>>
        +save(Product) Product
        +findById(String) Optional~Product~
        +findAll() List~Product~
        +findBySellerId(String) List~Product~
        +findByStatus(ProductStatus) List~Product~
        +deleteById(String)
        +updateQuantity(String, int)
    }
    class CategoryRepository {
        <<interface>>
        +save(Category) Category
        +findById(String) Optional~Category~
        +findByName(String) Optional~Category~
        +findAll() List~Category~
        +deleteById(String)
    }
    class AuctionRepository {
        <<interface>>
        +save(Auction) Auction
        +findById(String) Optional~Auction~
        +findByProductId(String) Optional~Auction~
        +findAllByProductId(String) List~Auction~
        +findAll() List~Auction~
        +deleteById(String)
    }
    class BidRepository {
        <<interface>>
        +save(Bid) Bid
        +findById(String) Optional~Bid~
        +findByAuctionId(String) List~Bid~
        +findByBidderId(String) List~Bid~
        +findHighestBidByAuctionId(String) Optional~Bid~
    }
    class TransactionRepository {
        <<interface>>
        +save(BidTransaction) BidTransaction
        +findByUserId(String) List~BidTransaction~
        +findByAuctionId(String) List~BidTransaction~
        +findAll() List~BidTransaction~
    }
    class StockHistoryRepository {
        <<interface>>
        +save(StockHistory) StockHistory
        +findByProductId(String) List~StockHistory~
    }

    %% ========== NETWORK / SOCKET ==========
    class AuctionServer {
        -ServerSocket serverSocket
        -ConnectionHub hub
        -RequestRouter router
        -ExecutorService clients
        -Set~ClientHandler~ handlers
        -boolean running
        +open(int, ConnectionHub, RequestRouter) AuctionServer
        +start()
        +stop()
        +getPort() int
    }
    class SocketLifecycle {
        <<Component>>
        -AuctionServer server
        +start()
        +stop()
        +getPort() int
    }
    class ClientHandler {
        -Socket socket
        -RequestRouter router
        -ConnectionHub hub
        -PrintWriter out
        +run()
        +send(String)
        +close()
    }
    class RequestRouter {
        <<Component>>
        -ConnectionHub hub
        -AuthService auth
        -SessionService sessions
        -UserService userService
        -PermissionService permissions
        -AuctionService auctions
        -BidService bidService
        -WalletService wallet
        -TransactionService transactions
        -ItemHandler itemHandler
        -StockHandler stockHandler
        +route(Request, ClientHandler) Response
    }
    class ConnectionHub {
        -Set~ClientHandler~ clients
        -Set~ClientHandler~ monitors
        +connected(ClientHandler)
        +disconnected(ClientHandler)
        +subscribe(ClientHandler)
        +unsubscribe(ClientHandler)
        +snapshot() SystemMonitorDTO
    }
    class AuctionSubscriptionRegistry {
        -Map~String,Set~ClientHandler~~ byAuction
        +subscribe(String, ClientHandler)
        +unsubscribe(String, ClientHandler)
        +broadcast(String, String)
    }
    class BidSubscribeSupport {
        +subscribe(Request, ClientHandler) Response
        +unsubscribe(Request, ClientHandler) Response
    }
    class ItemHandler {
        +createItem(Request) Response
        +getMyItems(Request) Response
        +deleteItem(Request) Response
        +getItemsForApproval(Request) Response
        +updateItemApprovalStatus(Request) Response
    }
    class StockHandler {
        +restock(Request) Response
        +withdraw(Request) Response
        +history(Request) Response
    }
    class AuctionTimerTask {
        <<Component>>
        +tick()
    }
    class AuthController {
        <<RestController>>
        +login / register / logout
    }
    class ProductController {
        <<RestController>>
        +CRUD sản phẩm seller
    }
    class AdminProductController {
        <<RestController>>
        +duyệt / từ chối sản phẩm
    }
    class AuctionController {
        <<RestController>>
        +trạng thái phiên
    }
    class BidController {
        <<RestController>>
        +đặt giá
    }

    SocketLifecycle --> AuctionServer
    AuctionServer --> ClientHandler
    ClientHandler --> RequestRouter
    RequestRouter --> AuthService
    RequestRouter --> UserService
    RequestRouter --> SessionService
    RequestRouter --> PermissionService
    RequestRouter --> AuctionService
    RequestRouter --> BidService
    RequestRouter --> WalletService
    RequestRouter --> TransactionService
    RequestRouter --> ItemHandler
    RequestRouter --> StockHandler
    RequestRouter --> BidSubscribeSupport
    RequestRouter --> ConnectionHub
    ItemHandler --> ProductService
    StockHandler --> StockService
    BidSubscribeSupport --> AuctionSubscriptionRegistry
    AuctionTimerTask --> AuctionService
    AuthController --> AuthService
    ProductController --> ProductService
    AdminProductController --> ProductService
    AuctionController --> AuctionService
    BidController --> BidService
```

## Chú thích ký hiệu (legend)

### Khung class

| Ký hiệu | Ý nghĩa |
|---------|---------|
| 3 khung (tên / giữa / dưới) | Tên class · **attribute/field** · **method** |
| `<<interface>>` | Interface (chỉ khai báo, chưa viết code) |
| `<<enumeration>>` | Enum (tập giá trị cố định) |
| `<<Singleton>>` | Pattern Singleton (một instance toàn hệ thống) |
| `<<Component>>` | Bean Spring / thành phần hệ thống |
| `<<RestController>>` | Controller REST (HTTP); luồng chính app vẫn là socket |
| `-` trước tên | `private` |
| `#` trước tên | `protected` |
| `+` trước tên | `public` |
| `*method()` | Method trừu tượng (abstract) |
| `List~Bid~` | Generic: `List<Bid>` (Mermaid dùng `~` thay `<>`) |

### Mũi tên / quan hệ

| Ký hiệu Mermaid | Hình vẽ | Ý nghĩa trong sơ đồ này |
|-----------------|---------|-------------------------|
| `A <|-- B` | Mũi đặc, đường liền | **Kế thừa** (extends): `B` là subclass của `A` |
| `A <|.. B` | Mũi đặc, **nét đứt** | **Thực thi interface** (implements): `B` implement `A` |
| `A *-- B` | Hình thoi đặc | **Composition** (thành phần sở hữu): `A` chứa `B`; `B` không tồn tại độc lập ngoài `A` (vd. `User *-- Wallet`) |
| `A o-- B` | Hình thoi rỗng | **Aggregation** (tập hợp): `A` gom nhiều `B`, `B` vẫn có thể độc lập (vd. `AuctionManager o-- Auction`) |
| `A --> B` | Mũi thường, đường liền | **Association / dependency dùng object**: `A` giữ hoặc gọi `B` trực tiếp |
| `A ..> B` | Mũi thường, **nét đứt** | **Liên kết lỏng qua id**: chỉ lưu `String` id, không giữ object (vd. `Bid ..> Auction : auctionId`) |
| `"1" *-- "*"` | Số trên cạnh | **Bản số** (multiplicity): 1–nhiều, nhiều–nhiều… |
| Nhãn sau `: ` | Chữ trên mũi tên | Vai trò / field / ý nghĩa quan hệ (vd. `: sellerId`) |

### Ví dụ nhanh trên sơ đồ

- `User <|-- Bidder` → Bidder kế thừa User  
- `AuthService <|.. AuthServiceImpl` → Impl thực thi interface  
- `User *-- Wallet` → mỗi User sở hữu một Wallet  
- `AuctionManager o-- Auction` → manager quản lý nhiều Auction trong map  
- `RequestRouter --> WalletService` → router gọi service  
- `Bid ..> Auction : auctionId` → Bid chỉ giữ `auctionId`, không giữ object Auction  

## Ghi chú trạng thái & type

| Thực thể | Giá trị |
|----------|---------|
| `Auction.status` | `OPEN` → `RUNNING` → `WAITING_PAYMENT` / `FINISHED` → `PAID`, hoặc `CANCELED` (protocol: `AuctionStatus`) |
| `BidTransaction.type` | `DEPOSIT`, `WITHDRAW`, `HOLD`, `REFUND`, `PAYMENT` (protocol: `TransactionType`) |
| `Bid.bidType` | `MANUAL` \| `AUTO` |
| `Product.status` | `PENDING`, `ACTIVE`, `SOLD`, `CANCELLED` |
| `Product.approvalStatus` | `ItemApprovalStatus` (protocol) |
| `WalletServiceImpl.holds` | Map RAM `userId\|auctionId → amount` (số dư nằm ở `User.wallet` / DB) |
| `AuctionManager` | Singleton giữ `store` + `liveMap`; `AuctionServiceImpl` dùng manager + `AuctionRepository` |

## Luồng chính (socket)

1. Client gửi `Request`/`ActionType` → `ClientHandler` → `RequestRouter`.
2. Tạo phiên (`CREATE_AUCTION`) → `AuctionService.create` → `OPEN`, lưu DB + `AuctionManager.store`.
3. `AuctionTimerTask` / `START_AUCTION` → `start` → `RUNNING`, đăng ký `LiveAuction` vào `BidService`.
4. `PLACE_BID` → `BidService.placeBid` → lần đầu `WalletService.holdDeposit` (+ ghi `HOLD`).
5. Hết giờ → `finish`: hoàn cọc người thua (`REFUND`), winner → `WAITING_PAYMENT`.
6. `PAY_AUCTION` → `WalletService.settlePayment` (`PAYMENT` / có thể `REFUND` dư cọc) → `PAID`.

## Module liên quan (không vẽ hết DTO/UI)

| Module | Vai trò |
|--------|---------|
| `auction-protocol` | `Request` / `Response` / `ActionType`, DTO, enum dùng chung |
| `auction-client` | JavaFX UI + `*Client` gọi socket; không chứa entity server |
| `auction-server` | Domain, service, repository JPA, socket `RequestRouter` |
