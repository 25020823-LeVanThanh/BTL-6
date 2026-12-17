// Điều phối theo ActionType: chọn handler/nghiệp vụ và trả Response.
package com.auctionuet.server.network.server;

import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Account;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;
import com.auctionuet.server.model.BidTransaction;
import com.auctionuet.server.model.Role;
import com.auctionuet.server.model.Session;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.AutoBidConfig;
import com.auctionuet.server.model.LiveAuction;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.AuthService;
import com.auctionuet.server.service.BidService;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.TransactionService;
import com.auctionuet.server.service.UserService;
import com.auctionuet.server.service.WalletService;
import com.auctionuet.server.exception.AuctionClosedException;
import com.auctionuet.server.exception.InvalidBidException;
import com.auctionuet.server.repository.AuctionRepository;
import com.auctionuet.server.repository.ProductRepository;
import com.auctionuet.server.network.handler.ItemHandler;
import com.auctionuet.server.network.handler.StockHandler;
import com.auctionuet.server.service.StockService;
import com.auctionuet.server.mapper.ItemMapper;
import com.auctionuet.protocol.dto.request.auth.LoginRequestDTO;
import com.auctionuet.protocol.dto.request.auth.RegisterRequestDTO;
import com.auctionuet.server.util.AccountKeys;
import com.auctionuet.server.util.ReputationTransactionCounter;
import com.auctionuet.protocol.dto.request.user.UpdateProfileRequestDTO;
import com.auctionuet.protocol.dto.request.wallet.AmountRequestDTO;
import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.dto.response.wallet.WalletResponseDTO;
import com.auctionuet.protocol.enums.TransactionType;
import com.auctionuet.protocol.PushActionType;
import com.auctionuet.protocol.PushMessage;
import com.auctionuet.protocol.dto.push.PushEvents;
import com.auctionuet.protocol.util.ReputationCalculator;
import com.auctionuet.protocol.util.TransactionDescriptions;
import com.auctionuet.server.model.Wallet;

import com.auctionuet.protocol.dto.request.auction.CreateAuctionRequestDTO;
import com.auctionuet.protocol.dto.request.admin.AdminCancelAuctionRequestDTO;
import com.auctionuet.protocol.dto.request.admin.GetAllUsersRequestDTO;
import com.auctionuet.protocol.dto.request.admin.GetGlobalTransactionsRequestDTO;
import com.auctionuet.protocol.dto.request.admin.UpdateUserStatusRequestDTO;
import com.auctionuet.protocol.dto.request.bid.PlaceBidRequestDTO;
import com.auctionuet.protocol.dto.request.bid.AuctionIdRequestDTO;
import com.auctionuet.protocol.dto.request.bid.SetAutoBidRequestDTO;
import com.auctionuet.protocol.dto.response.admin.AdminUserDTO;
import com.auctionuet.protocol.dto.response.admin.FinancialSummaryDTO;
import com.auctionuet.protocol.dto.response.bid.BidDTO;
import com.auctionuet.protocol.dto.response.bid.AutoBidConfigDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.enums.BidType;
import com.auctionuet.protocol.enums.AuctionStatus;
import com.auctionuet.protocol.enums.AutoBidStatus;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.List;
import java.util.Map;

/**
 * Đổi ActionType thành lời gọi service.
 * PING, LOGIN, LOGOUT, admin hệ thống, phiên đấu giá và đặt giá xử lý tại đây.
 * Catalog được xử lý thông qua ItemHandler.
 * Các yêu cầu chưa được gắn handler sẽ trả ERROR.
 */

@AllArgsConstructor
@Component
public final class RequestRouter {
    private final ConnectionHub hub;
    private final AuthService auth;
    private final SessionService sessions;
    private final UserService userService;
    private final PermissionService permissions;
    private final TransactionService transactions;
    private final AuctionService auctions;
    private final AuctionRepository auctionRepository;
    private final ProductRepository products;
    private final BidService bidService;
    private final BidSubscribeSupport bidSubscribe;
    private final WalletService wallet;
    private final ItemHandler itemHandler;
    private final StockHandler stockHandler;
    private final StockService stockService;

    public Response route(Request request, ClientHandler client) {
        if (request == null || request.getAction() == null) {
            return Response.error("Request không hợp lệ");
        }
        bindClientIfAuthed(request, client);
        try {
            return switch (request.getAction()) {
                case PING -> Response.ok("pong");
                case LOGIN -> login(request, client);
                case REGISTER -> register(request);
                case LOGOUT -> logout(request, client);
                case GET_ALL_USERS -> listUsers(request);
                case UPDATE_USER_STATUS -> updateUserStatus(request);
                case ADMIN_CANCEL_AUCTION -> cancelAuction(request);
                case SELLER_CANCEL_AUCTION -> sellerCancelAuction(request);
                case GET_FINANCIAL_SUMMARY -> financialSummary(request);
                case GET_GLOBAL_TRANSACTIONS -> globalTransactions(request);
                case SUBSCRIBE_SYSTEM_MONITOR -> subscribeMonitor(request, client);
                case UNSUBSCRIBE_SYSTEM_MONITOR -> unsubscribeMonitor(request, client);
                case SUBSCRIBE -> bidSubscribe.subscribe(request, client);
                case UNSUBSCRIBE -> bidSubscribe.unsubscribe(request, client);
                case PLACE_BID -> placeBid(request);
                case GET_BID_HISTORY -> getBidHistory(request);
                case CREATE_AUCTION -> createAuction(request);
                case START_AUCTION -> startAuction(request);
                case GET_AUCTIONS -> getAuctions(request);
                case GET_AUCTION_DETAIL -> getAuctionDetail(request);
                case PAY_AUCTION -> payAuction(request);
                case GET_MY_PENDING_PAYMENTS -> getMyPendingPayments(request);
                case REQUEST_DELIVERY -> requestDelivery(request);
                case CONFIRM_DELIVERY -> confirmDelivery(request);
                case SET_AUTO_BID -> setAutoBid(request);
                case CANCEL_AUTO_BID -> cancelAutoBid(request);
                case CHECK_AUTO_BID -> checkAutoBid(request);
                case GET_PROFILE -> getProfile(request);
                case UPDATE_PROFILE -> updateProfile(request);
                case GET_WALLET -> getWallet(request);
                case DEPOSIT -> deposit(request);
                case WITHDRAW -> withdraw(request);
                case GET_MY_TRANSACTIONS -> getMyTransactions(request);
                // Xử lý các yêu cầu quản lý vật phẩm
                case CREATE_ITEM -> itemHandler.createItem(request);
                case GET_MY_ITEMS -> itemHandler.getMyItems(request);
                case DELETE_ITEM -> itemHandler.deleteItem(request);
                case RESTOCK_ITEM -> routeRestockOrWithdraw(request);
                case WITHDRAW_ITEM -> stockHandler.withdraw(request);
                case GET_ITEM_STOCK_HISTORY -> stockHandler.history(request);
                case GET_ITEM_AUCTION_HISTORY ->
                        itemHandler.getItemAuctionHistory(request, (auction, viewer) -> this.toAuctionDto(auction, viewer));    // Sử dụng Lambda để truyền phương thức chuyển đổi Auction thành AuctionDTO

                // Xử lý các yêu cầu xét duyệt vật phẩm
                case GET_ITEMS_FOR_APPROVAL -> itemHandler.getItemsForApproval(request);
                case UPDATE_ITEM_APPROVAL_STATUS -> itemHandler.updateItemApprovalStatus(request);
                case GET_ITEM_APPROVAL_SETTINGS -> itemHandler.getItemApprovalSettings(request);
                case UPDATE_ITEM_APPROVAL_SETTINGS -> itemHandler.updateItemApprovalSettings(request);
                case DELETE_USER -> deleteUser(request);
                case UPDATE_ROLE -> updateRole(request);
                case UPDATE_ITEM -> itemHandler.updateItem(request);

                default -> Response.error("Chưa gắn handler cho " + request.getAction().name());
            };
        } catch (AuthFailure failure) {
            return failure.unauthorized
                    ? Response.unauthorized(failure.getMessage())
                    : Response.error(failure.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Response.error(e.getMessage());
        } catch (SecurityException e) {
            String message = e.getMessage();
            // Xử lý lỗi xác thực và phân quyền của các chức năng vật phẩm
            return switch (request.getAction()) {
                case CREATE_ITEM,
                     GET_MY_ITEMS,
                     UPDATE_ITEM,
                     DELETE_ITEM,
                     RESTOCK_ITEM,
                     WITHDRAW_ITEM,
                     GET_ITEM_STOCK_HISTORY,
                     GET_ITEM_AUCTION_HISTORY,
                     GET_ITEMS_FOR_APPROVAL,
                     UPDATE_ITEM_APPROVAL_STATUS,
                     GET_ITEM_APPROVAL_SETTINGS,
                     UPDATE_ITEM_APPROVAL_SETTINGS -> Response.unauthorized(
                        message != null && !message.isBlank()
                                ? message : "Access denied");

                // Giữ nguyên cách xử lý lỗi của các chức năng khác
                default -> Response.error(message != null && !message.isBlank() ? message : "Lỗi server");
            };
        } catch (RuntimeException e) {
            String message = e.getMessage();
            return Response.error(message != null && !message.isBlank() ? message : "Lỗi server");
        }
    }

    public AuctionService auctions() {
        return auctions;
    }

    /** RESTOCK_ITEM: nếu data có changeType=OUT / withdraw=true thì chuyển sang rút. */
    private Response routeRestockOrWithdraw(Request request) {
        if (isWithdrawPayload(request)) {
            return stockHandler.withdraw(request);
        }
        return stockHandler.restock(request);
    }

    private static boolean isWithdrawPayload(Request request) {
        if (request == null || request.getData() == null) {
            return false;
        }
        Object changeType = request.getData().get("changeType");
        if (changeType != null && "OUT".equalsIgnoreCase(String.valueOf(changeType).trim())) {
            return true;
        }
        Object withdraw = request.getData().get("withdraw");
        return Boolean.TRUE.equals(withdraw) || "true".equalsIgnoreCase(String.valueOf(withdraw));
    }

    private Response getBidHistory(Request request) {
        requireUser(request);
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        List<BidDTO> result = new ArrayList<>();
        for (Bid bid : bidService.getBidHistory(dto.getAuctionId())) {
            result.add(toBidDtoFromHistory(bid));
        }
        return Response.ok(result);
    }

    private BidDTO toBidDtoFromHistory(Bid bid) {
        User bidder = userService.getUserById(bid.getBidderId()).orElse(null);
        if (bidder != null) {
            return toBidDto(bid, bidder);
        }
        return new BidDTO(
                bid.getId(),
                bid.getAuctionId(),
                bid.getAmount(),
                bid.getTimestamp(),
                new UserDTO(bid.getBidderId(), null, null, null, null),
                toBidType(bid));
    }

    private Response login(Request request, ClientHandler client) {
        try {
            LoginRequestDTO dto = request.getDataAs(LoginRequestDTO.class);
            if (dto == null) {
                dto = new LoginRequestDTO();
                dto.setUsername(text(request, "username"));
                dto.setPassword(text(request, "password"));
                dto.setRole(text(request, "role"));
            }
            Role role = parseLoginRole(dto.getRole());
            Session session = auth.login(dto.getUsername(), dto.getPassword(), role);
            User user = sessions.getUserByToken(session.getToken())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
            Account account = user.getAccount();
            if (account != null && !account.isActive()) {
                auth.logout(session.getToken());
                return Response.unauthorized("Tài khoản đã bị khóa");
            }
            hub.bindUser(client, user.getId());
            Map<String, Object> userBody = new LinkedHashMap<>();
            userBody.put("id", user.getId());
            userBody.put("username", usernameOf(user));
            userBody.put("fullName", user.getFullName());
            userBody.put("email", user.getEmail());
            userBody.put("role", user.getRole() != null ? user.getRole().name() : null);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("token", session.getToken());
            body.put("user", userBody);
            body.put("mustChangePassword", false);
            return Response.ok(body);
        } catch (IllegalArgumentException e) {
            return Response.unauthorized(e.getMessage());
        }
    }

    private Role parseLoginRole(String roleText) {
        if (roleText == null || roleText.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(roleText.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Vai trò không hợp lệ: " + roleText);
        }
    }

    private Response logout(Request request, ClientHandler client) {
        String token = request.getToken();
        if (token == null || token.isBlank()) {
            return Response.error("Thiếu token");
        }
        auth.logout(token);
        hub.unbind(client);
        return Response.ok("Đăng xuất thành công");
    }

    private Response listUsers(Request request) {
        requireAdmin(request);
        GetAllUsersRequestDTO filter = request.getData() == null
                ? new GetAllUsersRequestDTO()
                : request.getDataAs(GetAllUsersRequestDTO.class);
        var allAuctions = auctions.listAll();
        List<AdminUserDTO> result = new ArrayList<>();
        for (User user : userService.getAllUsers()) {
            if (matches(user, filter)) {
                result.add(toAdminUser(user, allAuctions));
            }
        }
        return Response.ok(result);
    }

    private Response updateUserStatus(Request request) {
        requireAdmin(request);
        UpdateUserStatusRequestDTO update = request.getDataAs(UpdateUserStatusRequestDTO.class);
        User user = userService.getUserById(update.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
        Account account = user.getAccount();
        if (account == null) {
            throw new IllegalArgumentException("Tài khoản không hợp lệ");
        }
        boolean blocking = update.getStatus() == AccountStatus.BLOCKED;
        account.setActive(!blocking);
        User saved = userService.updateUser(user);
        if (blocking) {
            notifyAccountBlocked(saved);
        }
        return Response.ok(toAdminUser(saved));
    }

    private void notifyAccountBlocked(User user) {
        sessions.invalidateSessionsForUser(user.getId());
        String message = "Tài khoản của bạn đã bị khóa bởi quản trị viên."
                + " Bạn sẽ được đưa về màn hình đăng nhập.";
        PushEvents.AccountBlockedPush data =
                new PushEvents.AccountBlockedPush(user.getId(), message);
        hub.pushToUser(user.getId(), new PushMessage(PushActionType.ACCOUNT_BLOCKED, data).toJson());
    }

    private void bindClientIfAuthed(Request request, ClientHandler client) {
        if (client == null || request.getToken() == null || request.getToken().isBlank()) {
            return;
        }
        sessions.getUserByToken(request.getToken())
                .ifPresent(user -> hub.bindUser(client, user.getId()));
    }
    private Response deleteUser(Request request) {
        requireAdmin(request);
        User currentAdmin = requireUser(request);

        String targetUserId = request.getDataString("userId");
        if (targetUserId == null || targetUserId.isBlank()) {
            targetUserId = request.getDataString("id");
        }
        if (targetUserId == null || targetUserId.isBlank()) {
            throw new IllegalArgumentException("Thiếu userId cần xóa");
        }
        if (targetUserId.equals(currentAdmin.getId())) {
            throw new IllegalArgumentException("Không thể tự xóa tài khoản đang đăng nhập");
        }

        userService.getUserById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
        userService.deleteUser(targetUserId);
        return Response.ok("Xóa người dùng thành công");
    }

    private Response updateRole(Request request) {
        requireAdmin(request);
        User currentAdmin = requireUser(request);

        String targetUserId = request.getDataString("userId");
        if (targetUserId == null || targetUserId.isBlank()) {
            targetUserId = request.getDataString("id");
        }
        String roleStr = request.getDataString("role");
        if (targetUserId == null || targetUserId.isBlank() || roleStr == null || roleStr.isBlank()) {
            throw new IllegalArgumentException("Thiếu userId hoặc role mới");
        }
        if (targetUserId.equals(currentAdmin.getId())) {
            throw new IllegalArgumentException("Không thể tự thay đổi vai trò của chính mình");
        }

        Role newRole;
        try {
            newRole = Role.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Vai trò không hợp lệ: " + roleStr);
        }

        User user = userService.getUserById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
        user.setRole(newRole);
        User saved = userService.updateUser(user);
        return Response.ok(toAdminUser(saved));
    }

    private Response cancelAuction(Request request) {
        requireAdmin(request);
        User admin = requireUser(request);
        AdminCancelAuctionRequestDTO cancel = request.getDataAs(AdminCancelAuctionRequestDTO.class);
        Auction auction = loadAuctionForCancel(cancel.getAuctionId());
        auctions.cancel(auction, cancel.getReason(), admin.getId());
        return finalizeCanceledAuction(auction, cancel.getReason());
    }

    /** Seller hủy phiên OPEN/RUNNING của mình; hoàn cọc mọi bidder + trả lại tồn kho. */
    private Response sellerCancelAuction(Request request) {
        User seller = requireUser(request);
        var dto = request.getDataAs(com.auctionuet.protocol.dto.request.auction.AuctionIdRequestDTO.class);
        Auction auction = loadAuctionForCancel(dto.getAuctionId());
        if (!seller.getId().equals(auction.getSellerId())) {
            throw new AuthFailure(true, "Chỉ người bán của phiên mới được hủy");
        }
        String status = auction.getStatus();
        if (!"OPEN".equals(status) && !"RUNNING".equals(status)) {
            throw new IllegalStateException("Chỉ hủy được phiên đang mở hoặc đang diễn ra");
        }
        String reason = "Người bán hủy phiên";
        auctions.cancel(auction, reason, seller.getId());
        return finalizeCanceledAuction(auction, reason);
    }

    private Auction loadAuctionForCancel(String auctionId) {
        AuctionManager manager = AuctionManager.getInstance();
        Auction auction = manager.findById(auctionId)
                .or(() -> auctionRepository.findById(auctionId))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên"));
        manager.getStore().putIfAbsent(auction.getId(), auction);
        return auction;
    }

    private Response finalizeCanceledAuction(Auction auction, String reason) {
        Auction canceled = AuctionManager.getInstance().getStore().get(auction.getId());
        if (canceled == null) {
            canceled = auction;
        }
        auctionRepository.save(canceled);
        restoreStockAfterCancel(canceled);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", canceled.getId());
        body.put("currentPrice", canceled.getCurrentPrice());
        body.put("depositAmount", canceled.getDepositAmount());
        body.put("startTime", canceled.getStartTime());
        body.put("endTime", canceled.getEndTime());
        body.put("status", "CANCELED");
        body.put("canceledReason", reason);
        body.put("title", canceled.getTitle());
        body.put("description", canceled.getDescription());
        return Response.ok(body);
    }

    private void restoreStockAfterCancel(Auction auction) {
        if (auction.getProductId() == null || auction.getProductId().isBlank()) {
            return;
        }
        products.findById(auction.getProductId()).ifPresent(product ->
                stockService.restore(product, auction.getQuantity()));
    }

    private Response financialSummary(Request request) {
        requireAdmin(request);
        double available = 0;
        double frozen = 0;
        for (User user : userService.getAllUsers()) {
            if (user.getWallet() != null) {
                available += Math.max(0, user.getWallet().getBalance());
            }
            if (user.getId() == null) {
                continue;
            }
            for (Auction auction : auctions.listAll()) {
                if (auction.getId() == null) {
                    continue;
                }
                String status = auction.getStatus();
                if (!"OPEN".equals(status) && !"RUNNING".equals(status)) {
                    continue;
                }
                if (wallet.hasHold(user.getId(), auction.getId())) {
                    frozen += Math.max(0, auction.getDepositAmount());
                }
            }
        }
        double penalty = 0;
        for (BidTransaction transaction : transactions.listAll()) {
            if (isPenalty(transaction.getType())) {
                penalty += Math.max(0, transaction.getAmount());
            }
        }
        return Response.ok(new FinancialSummaryDTO(available, frozen, penalty));
    }

    /**
     * Ví hiện chỉ ghi DEPOSIT/WITHDRAW/HOLD/REFUND/PAYMENT. Phạt cộng khi có dòng FORFEIT/PENALTY.
     */
    private static boolean isPenalty(String type) {
        if (type == null) {
            return false;
        }
        return "FORFEIT".equalsIgnoreCase(type)
                || "PENALTY".equalsIgnoreCase(type)
                || "AUCTION_DEPOSIT_FORFEIT".equalsIgnoreCase(type);
    }

    private Response globalTransactions(Request request) {
        requireAdmin(request);
        GetGlobalTransactionsRequestDTO filter = request.getData() == null
                ? new GetGlobalTransactionsRequestDTO()
                : request.getDataAs(GetGlobalTransactionsRequestDTO.class);
        List<TransactionDTO> rows = new ArrayList<>();
        for (BidTransaction transaction : transactions.listAll()) {
            if (!matchesGlobalTxFilter(filter, transaction)) {
                continue;
            }
            rows.add(toTransactionDto(transaction));
        }
        return Response.ok(rows);
    }

    private boolean matchesGlobalTxFilter(GetGlobalTransactionsRequestDTO filter, BidTransaction tx) {
        if (filter.getUserId() != null && !filter.getUserId().equals(tx.getUserId())) {
            return false;
        }
        return filter.getType() == null
                || (tx.getType() != null && filter.getType().name().equals(tx.getType()));
    }

    private TransactionDTO toTransactionDto(BidTransaction tx) {
        Auction auction = findAuction(tx.getAuctionId());
        String productName = productNameOf(auction);
        String username = userService.getUserById(tx.getUserId()).map(this::usernameOf).orElse(null);
        TransactionDTO dto = new TransactionDTO(
                tx.getId(),
                tx.getUserId(),
                tx.getAuctionId(),
                tx.getAmount(),
                parseTxType(tx.getType()),
                tx.getTimestamp(),
                tx.getTimestamp(),
                username,
                TransactionDescriptions.describe(
                        tx.getType(),
                        tx.getAuctionId(),
                        productName,
                        isAuctionSeller(tx.getUserId(), auction)));
        dto.setAuctionTitle(TransactionDescriptions.auctionTitle(
                auction != null ? auction.getTitle() : null, productName));
        return dto;
    }

    private boolean isAuctionSeller(String userId, Auction auction) {
        return auction != null && userId != null && userId.equals(auction.getSellerId());
    }

    private TransactionType parseTxType(String type) {
        if (type == null) {
            return null;
        }
        try {
            return TransactionType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private Auction findAuction(String auctionId) {
        if (auctionId == null || auctionId.isBlank()) {
            return null;
        }
        return auctions.findById(auctionId)
                .or(() -> auctionRepository.findById(auctionId))
                .orElse(null);
    }

    private String productNameOf(Auction auction) {
        if (auction == null || auction.getProductId() == null) {
            return null;
        }
        return products.findById(auction.getProductId())
                .map(Product::getItem)
                .map(item -> item != null ? item.getName() : null)
                .orElse(null);
    }

    private Response subscribeMonitor(Request request, ClientHandler client) {
        requireAdmin(request);
        hub.subscribe(client);
        return Response.ok(hub.snapshot());
    }

    private Response unsubscribeMonitor(Request request, ClientHandler client) {
        requireAdmin(request);
        hub.unsubscribe(client);
        return Response.ok("Đã hủy đăng ký giám sát");
    }

    private void requireAdmin(Request request) {
        User user = sessions.getUserByToken(request.getToken()).orElse(null);
        if (user == null) {
            throw new AuthFailure(false, "Token không hợp lệ hoặc đã hết hạn");
        }
        if (!permissions.isAdmin(user)) {
            throw new AuthFailure(true, "Bạn không có quyền quản trị");
        }
    }

    private boolean matches(User user, GetAllUsersRequestDTO filter) {
        String username = usernameOf(user);
        if (username == null || username.isBlank() || user.getId() == null || user.getRole() == null) {
            return false;
        }
        if (filter.getUsernameQuery() != null && !filter.getUsernameQuery().isBlank()
                && !username.toLowerCase().contains(filter.getUsernameQuery().toLowerCase())) {
            return false;
        }
        if (filter.getRole() != null && !filter.getRole().name().equals(user.getRole().name())) {
            return false;
        }
        return filter.getStatus() == null || filter.getStatus() == statusOf(user);
    }

    private AdminUserDTO toAdminUser(User user) {
        return toAdminUser(user, auctions.listAll());
    }

    private AdminUserDTO toAdminUser(User user, Iterable<Auction> allAuctions) {
        Role role = user.getRole();
        int stars = ReputationCalculator.starsFromCounts(
                ReputationTransactionCounter.forUser(role, user.getId(), allAuctions));
        return new AdminUserDTO(
                user.getId(),
                usernameOf(user),
                role == null ? null : UserRole.valueOf(role.name()),
                statusOf(user),
                stars);
    }

    private User requireUser(Request request) {
        User user = sessions.getUserByToken(request.getToken()).orElse(null);
        if (user == null) {
            throw new AuthFailure(false, "Token không hợp lệ hoặc đã hết hạn");
        }
        return user;
    }

    private AccountStatus statusOf(User user) {
        Account account = user.getAccount();
        return account != null && account.isActive() ? AccountStatus.ACTIVE : AccountStatus.BLOCKED;
    }

    private String usernameOf(User user) {
        Account account = user.getAccount();
        return account != null ? AccountKeys.display(account.getUsername()) : null;
    }

    private String text(Request request, String key) {
        if (request.getData() == null) {
            return null;
        }
        return request.getDataString(key);
    }

    private static final class AuthFailure extends RuntimeException {
        private final boolean unauthorized;

        private AuthFailure(boolean unauthorized, String message) {
            super(message);
            this.unauthorized = unauthorized;
        }
    }

    private Response placeBid(Request request) {
        User user = requireUser(request);
        PlaceBidRequestDTO dto = request.getDataAs(PlaceBidRequestDTO.class);
        try {
            Bid bid = bidService.placeBid(dto.getAuctionId(), user.getId(), dto.getAmount());
            return Response.ok(toBidDto(bid, user));
        } catch (AuctionClosedException | InvalidBidException e) {
            return Response.error(e.getMessage());
        }
    }

    private BidDTO toBidDto(Bid bid, User bidder) {
        return new BidDTO(
                bid.getId(),
                bid.getAuctionId(),
                bid.getAmount(),
                bid.getTimestamp(),
                toUserDto(bidder),
                toBidType(bid));
    }

    private UserDTO toUserDto(User user) {
        Role role = user.getRole();
        return new UserDTO(
                user.getId(),
                usernameOf(user),
                user.getFullName(),
                user.getEmail(),
                role == null ? null : UserRole.valueOf(role.name()));
    }

    private Response createAuction(Request request) {
        User seller = requireUser(request);
        CreateAuctionRequestDTO dto = request.getDataAs(CreateAuctionRequestDTO.class);
        Product product = products.findById(dto.getItemId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));
        stockService.requireAvailable(product, dto.getQuantity());
        double startPrice = product.getStartingPrice().doubleValue();
        Auction auction = buildAuction(dto, seller.getId(), startPrice);
        Auction created = auctions.create(auction);
        stockService.consume(product, dto.getQuantity());
        return Response.ok(toAuctionDto(created, dto, seller));
    }

    private Auction buildAuction(CreateAuctionRequestDTO dto, String sellerId, double startPrice) {
        Auction auction = new Auction();
        auction.setId(UUID.randomUUID().toString());
        auction.setProductId(dto.getItemId());
        auction.setSellerId(sellerId);
        auction.setStartingPrice(startPrice);
        auction.setCurrentPrice(startPrice);
        auction.setBidIncrement(dto.getBidIncrement());
        auction.setDepositAmount(dto.getDepositAmount() > 0 ? dto.getDepositAmount() : Math.max(1, startPrice * 0.10));
        auction.setQuantity(Math.max(1, dto.getQuantity()));
        auction.setStartTime(dto.getStartTime());
        auction.setEndTime(dto.getEndTime());
        auction.setTitle(dto.getTitle());
        auction.setDescription(dto.getDescription());
        auction.setAntiSnipingWindowSeconds(dto.getAntiSnipingWindowSeconds());
        auction.setAntiSnipingExtensionSeconds(dto.getAntiSnipingExtensionSeconds());
        return auction;
    }

    private AuctionDTO toAuctionDto(Auction auction, CreateAuctionRequestDTO dto, User seller) {
        AuctionDTO out = new AuctionDTO();
        out.setId(auction.getId());
        out.setTitle(dto.getTitle());
        out.setDescription(dto.getDescription());
        out.setStatus(AuctionStatus.valueOf(auction.getStatus()));
        out.setStartTime(auction.getStartTime());
        out.setEndTime(auction.getEndTime());
        out.setCurrentPrice(auction.getCurrentPrice());
        out.setStartingPrice(auction.getStartingPrice());
        out.setBidIncrement(auction.getBidIncrement());
        out.setDepositAmount(auction.getDepositAmount());
        out.setQuantity(auction.getQuantity());
        out.setAntiSnipingWindowSeconds(auction.getAntiSnipingWindowSeconds());
        out.setAntiSnipingExtensionSeconds(auction.getAntiSnipingExtensionSeconds());
        out.setSeller(toUserDto(seller));
        out.setCurrentUserDeposited(false);
        attachItem(out, auction);
        return out;
    }

    private Response startAuction(Request request) {
        User user = requireUser(request);
        var dto = request.getDataAs(
                com.auctionuet.protocol.dto.request.auction.AuctionIdRequestDTO.class);
        Auction auction = auctions.findById(dto.getAuctionId())
                .or(() -> auctionRepository.findById(dto.getAuctionId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên"));
        if (!user.getId().equals(auction.getSellerId())) {
            throw new AuthFailure(true, "Chỉ seller của phiên mới được start");
        }
        auctions.start(auction);
        return Response.ok("STARTED");
    }

    private Response getAuctions(Request request) {
        User viewer = requireUser(request);
        List<AuctionDTO> result = new ArrayList<>();
        for (Auction auction : auctions.listAll()) {
            Auction snapshot = auctions.getLive(auction.getId())
                    .map(a -> (Auction) a)
                    .orElse(auction);
            result.add(toAuctionDto(snapshot, viewer));
        }
        return Response.ok(result);
    }

    private Response getAuctionDetail(Request request) {
        User viewer = requireUser(request);
        var dto = request.getDataAs(
                com.auctionuet.protocol.dto.request.auction.AuctionIdRequestDTO.class);
        // RUNNING: ưu tiên LiveAuction để giá/leader khớp realtime
        Auction auction = auctions.getLive(dto.getAuctionId())
                .map(a -> (Auction) a)
                .or(() -> auctions.findById(dto.getAuctionId()))
                .or(() -> auctionRepository.findById(dto.getAuctionId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên"));
        return Response.ok(toAuctionDto(auction, viewer));
    }

    private AuctionDTO toAuctionDto(Auction auction, User viewer) {
        User seller = userService.getUserById(auction.getSellerId()).orElse(null);
        AuctionDTO out = new AuctionDTO();
        out.setId(auction.getId());
        out.setStatus(AuctionStatus.valueOf(auction.getStatus()));
        out.setStartTime(auction.getStartTime());
        out.setEndTime(auction.getEndTime());
        out.setCurrentPrice(auction.getCurrentPrice());
        out.setStartingPrice(auction.getStartingPrice());
        out.setBidIncrement(auction.getBidIncrement());
        out.setDepositAmount(auction.getDepositAmount());
        out.setQuantity(auction.getQuantity());
        out.setPaymentDeadlineAt(auction.getPaymentDeadlineAt());
        out.setAntiSnipingWindowSeconds(auction.getAntiSnipingWindowSeconds());
        out.setAntiSnipingExtensionSeconds(auction.getAntiSnipingExtensionSeconds());
        if (seller != null) {
            out.setSeller(toUserDto(seller));
        }
        if (auction.getWinnerId() != null) {
            userService.getUserById(auction.getWinnerId())
                    .ifPresent(w -> out.setWinner(toUserDto(w)));
        }
        // Model chưa lưu title — tạm null; sau bổ sung nếu có chỗ lưu
        out.setTitle(auction.getTitle());
        out.setDescription(auction.getDescription());
        out.setCurrentUserDeposited(wallet.hasHold(viewer.getId(), auction.getId()));
        attachItem(out, auction);
        out.setPaidAt(auction.getPaidAt());
        out.setDeliveryRecipientName(auction.getDeliveryRecipientName());
        out.setDeliveryAddress(auction.getDeliveryAddress());
        out.setDeliveryPhone(auction.getDeliveryPhone());
        out.setDeliveredAt(auction.getDeliveredAt());
        out.setCanceledReason(auction.getCanceledReason());
        out.setCanceledByUserId(auction.getCanceledByUserId());
        out.setCanceledAt(auction.getCanceledAt());
        out.setCurrentHighestBid(resolveHighestBid(auction));
        return out;
    }

    private BidDTO resolveHighestBid(Auction auction) {
        Bid best = null;
        for (Bid b : bidService.getBidHistory(auction.getId())) {
            if (best == null || b.getAmount() > best.getAmount()) {
                best = b;
            }
        }
        return best == null ? null : toBidDtoFromHistory(best);
    }

    private Response getMyPendingPayments(Request request) {
        User user = requireUser(request);
        List<AuctionDTO> result = new ArrayList<>();
        for (Auction auction : auctions.listAll()) {
            if (!user.getId().equals(auction.getWinnerId())) {
                continue;
            }
            String status = auction.getStatus();
            if ("WAITING_PAYMENT".equals(status) || "FINISHED".equals(status)) {
                result.add(toAuctionDto(auction, user));
            }
        }
        return Response.ok(result);
    }

    private Response payAuction(Request request) {
        User user = requireUser(request);
        var dto = request.getDataAs(
                com.auctionuet.protocol.dto.request.auction.AuctionIdRequestDTO.class);
        Auction auction = auctions.findById(dto.getAuctionId())
                .or(() -> auctionRepository.findById(dto.getAuctionId()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên"));
        if (!user.getId().equals(auction.getWinnerId())) {
            throw new AuthFailure(true, "Chỉ người thắng mới thanh toán");
        }
        if ("PAID".equals(auction.getStatus())) {
            return Response.ok("ALREADY_PAID");
        }
        if (!"WAITING_PAYMENT".equals(auction.getStatus())
                && !"FINISHED".equals(auction.getStatus())) {
            throw new IllegalStateException("Phiên chưa đến bước thanh toán");
        }
        wallet.settlePayment(
                user.getId(),
                auction.getSellerId(),
                auction.getId(),
                auction.getCurrentPrice(),
                0);
        auction.setStatus("PAID");
        auction.setPaidAt(LocalDateTime.now());
        AuctionManager.getInstance().getStore().put(auction.getId(), auction);
        auctionRepository.save(auction);
        return Response.ok("PAID");
    }

    /** Winner đã PAID gửi địa chỉ nhận — chưa xác nhận đã nhận hàng. */
    private Response requestDelivery(Request request) {
        User user = requireUser(request);
        var dto = request.getDataAs(
                com.auctionuet.protocol.dto.request.auction.RequestDeliveryDTO.class);
        Auction auction = requirePaidWinnerAuction(user, dto.getAuctionId());
        if (auction.getDeliveredAt() != null) {
            throw new IllegalStateException("Phiên đã được xác nhận giao hàng");
        }
        if (hasDeliveryRequest(auction)) {
            throw new IllegalStateException("Đã gửi thông tin giao hàng");
        }
        auction.setDeliveryRecipientName(dto.getRecipientName().trim());
        auction.setDeliveryAddress(dto.getAddress().trim());
        auction.setDeliveryPhone(dto.getPhone().trim());
        persistAuction(auction);
        return Response.ok(toAuctionDto(auction, user));
    }

    /** Winner xác nhận đã nhận hàng → tăng uy tín seller (delivered). */
    private Response confirmDelivery(Request request) {
        User user = requireUser(request);
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        Auction auction = requirePaidWinnerAuction(user, dto.getAuctionId());
        if (!hasDeliveryRequest(auction)) {
            throw new IllegalStateException("Chưa có thông tin giao hàng");
        }
        if (auction.getDeliveredAt() != null) {
            throw new IllegalStateException("Phiên đã được xác nhận giao hàng");
        }
        auction.setDeliveredAt(LocalDateTime.now());
        persistAuction(auction);
        return Response.ok(toAuctionDto(auction, user));
    }

    private Auction requirePaidWinnerAuction(User user, String auctionId) {
        Auction auction = auctions.findById(auctionId)
                .or(() -> auctionRepository.findById(auctionId))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên"));
        if (!user.getId().equals(auction.getWinnerId())) {
            throw new AuthFailure(true, "Chỉ người thắng mới thao tác giao hàng");
        }
        if (!"PAID".equals(auction.getStatus())) {
            throw new IllegalStateException("Chỉ thao tác sau khi đã thanh toán");
        }
        return auction;
    }

    private static boolean hasDeliveryRequest(Auction auction) {
        String name = auction.getDeliveryRecipientName();
        return name != null && !name.isBlank();
    }

    private void persistAuction(Auction auction) {
        AuctionManager.getInstance().getStore().put(auction.getId(), auction);
        auctionRepository.save(auction);
    }

    private Response setAutoBid(Request request) {
        User user = requireUser(request);
        SetAutoBidRequestDTO dto = request.getDataAs(SetAutoBidRequestDTO.class);
        bidService.setAutoBid(dto.getAuctionId(), user.getId(), dto.getMaxBid(), dto.getIncrement());
        return Response.ok("AUTO_BID_SET");
    }

    private Response cancelAutoBid(Request request) {
        User user = requireUser(request);
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        bidService.cancelAutoBid(dto.getAuctionId(), user.getId());
        return Response.ok("AUTO_BID_CANCELED");
    }

    private Response checkAutoBid(Request request) {
        User user = requireUser(request);
        AuctionIdRequestDTO dto = request.getDataAs(AuctionIdRequestDTO.class);
        AutoBidConfig cfg = bidService.checkAutoBid(dto.getAuctionId(), user.getId());
        if (cfg == null) {
            return Response.ok(null); // client: state == null → chưa bật
        }
        return Response.ok(toAutoBidDto(cfg, user.getId()));
    }

    private AutoBidConfigDTO toAutoBidDto(AutoBidConfig cfg, String userId) {
        String leaderId = auctions.getLive(cfg.getAuctionId())
                .map(LiveAuction::getCurrentLeaderId)
                .orElseGet(() -> auctions.findById(cfg.getAuctionId())
                        .map(Auction::getCurrentLeaderId)
                        .orElse(null));

        AutoBidStatus status;
        if (userId.equals(leaderId)) {
            status = AutoBidStatus.PROTECTING;
        } else if (!bidService.canAutoRespond(cfg.getAuctionId(), userId)) {
            status = AutoBidStatus.INEFFECTIVE;
        } else {
            status = AutoBidStatus.ACTIVE;
        }

        return new AutoBidConfigDTO(status, cfg.getMaxBid(), cfg.getIncrement(), cfg.getMaxBid());
    }

    private static BidType toBidType(Bid bid) {
        if (bid.getBidType() != null && "AUTO".equalsIgnoreCase(bid.getBidType())) {
            return BidType.AUTO;
        }
        return BidType.MANUAL;
    }

    private void attachItem(AuctionDTO out, Auction auction) {
        if (auction.getProductId() == null) {
            return;
        }
        products.findById(auction.getProductId()).ifPresent(product -> {
            out.setItem(ItemMapper.toDto(product));
        });
    }

    private Response register(Request request) {
        RegisterRequestDTO dto = request.getDataAs(RegisterRequestDTO.class);
        Role role = Role.BIDDER;
        if (dto.getRole() != null && !dto.getRole().isBlank()) {
            try {
                role = Role.valueOf(dto.getRole().trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Vai trò không hợp lệ: " + dto.getRole());
            }
        }
        User created = auth.register(
                dto.getUsername(),
                dto.getPassword(),
                dto.getFullName(),
                dto.getEmail(),
                role);
        return Response.ok(toUserDto(created));
    }

    private Response getProfile(Request request) {
        User user = requireUser(request);
        return Response.ok(toUserDto(user));
    }

    private Response updateProfile(Request request) {
        User currentUser = requireUser(request);
        UpdateProfileRequestDTO dto = request.getDataAs(UpdateProfileRequestDTO.class);

        if (dto.getNewPassword() != null && !dto.getNewPassword().isBlank()) {
            auth.changePassword(currentUser.getId(), dto.getCurrentPassword(), dto.getNewPassword());
            currentUser = userService.getUserById(currentUser.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
        }

        boolean changed = false;
        if (dto.getUsername() != null && !dto.getUsername().isBlank()) {
            String newUsername = dto.getUsername().trim();
            String currentUsername = usernameOf(currentUser);
            if (!newUsername.equalsIgnoreCase(currentUsername)) {
                Role role = currentUser.getRole() != null ? currentUser.getRole() : Role.BIDDER;
                String storageKey = AccountKeys.storage(newUsername, role);
                String selfId = currentUser.getId();
                userService.getUserByUsername(storageKey).ifPresent(existing -> {
                    throw new IllegalArgumentException("Tên đăng nhập đã tồn tại cho vai trò này");
                });
                userService.getUserByUsername(newUsername).ifPresent(existing -> {
                    if (existing.getRole() == role && !existing.getId().equals(selfId)) {
                        throw new IllegalArgumentException("Tên đăng nhập đã tồn tại cho vai trò này");
                    }
                });
                if (currentUser.getAccount() != null) {
                    currentUser.getAccount().setUsername(storageKey);
                    changed = true;
                }
            }
        }

        if (dto.getFullName() != null && !dto.getFullName().isBlank()) {
            currentUser.setFullName(dto.getFullName().trim());
            changed = true;
        }

        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            currentUser.setEmail(dto.getEmail().trim());
            changed = true;
        }

        if (changed) {
            currentUser = userService.updateUser(currentUser);
        }

        return Response.ok(toUserDto(currentUser));
    }

    private Response getWallet(Request request) {
        User user = requireUser(request);
        return Response.ok(buildWalletResponse(user));
    }

    private Response deposit(Request request) {
        User user = requireUser(request);
        AmountRequestDTO dto = request.getDataAs(AmountRequestDTO.class);
        wallet.deposit(user.getId(), dto.getAmount());
        User updated = userService.getUserById(user.getId()).orElse(user);
        return Response.ok(buildWalletResponse(updated));
    }

    private Response withdraw(Request request) {
        User user = requireUser(request);
        AmountRequestDTO dto = request.getDataAs(AmountRequestDTO.class);
        wallet.withdraw(user.getId(), dto.getAmount());
        User updated = userService.getUserById(user.getId()).orElse(user);
        return Response.ok(buildWalletResponse(updated));
    }

    private Response getMyTransactions(Request request) {
        User user = requireUser(request);
        String username = usernameOf(user);
        List<TransactionDTO> result = new ArrayList<>();
        for (BidTransaction tx : transactions.findByUser(user.getId())) {
            TransactionDTO dto = toTransactionDto(tx);
            dto.setUsernameSnapshot(username);
            result.add(dto);
        }
        return Response.ok(result);
    }

    private WalletResponseDTO buildWalletResponse(User user) {
        double available = wallet.getBalance(user.getId());
        double frozen = 0.0;
        for (Auction auction : auctions.listAll()) {
            if (auction.getId() == null) {
                continue;
            }
            String status = auction.getStatus();
            if (("OPEN".equals(status) || "RUNNING".equals(status))
                    && wallet.hasHold(user.getId(), auction.getId())) {
                frozen += Math.max(0.0, auction.getDepositAmount());
            }
        }
        Wallet w = user.getWallet();
        String walletId = (w != null && w.getWalletId() != null) ? w.getWalletId() : ("W_" + user.getId());
        return new WalletResponseDTO(walletId, user.getId(), available, frozen, "VND", null);
    }
}
