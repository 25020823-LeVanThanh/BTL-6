//giải quyết các bài toán kỹ thuật cốt lõi của một hệ thống đấu giá thời gian thực
package com.auctionuet.server.service.impl;

import com.auctionuet.server.exception.AuctionClosedException;
import com.auctionuet.server.exception.InvalidBidException;
import com.auctionuet.server.manager.AuctionManager;
import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.AutoBidConfig;
import com.auctionuet.server.model.Bid;
import com.auctionuet.server.model.LiveAuction;
import com.auctionuet.server.service.AuctionService;
import com.auctionuet.server.service.BidService;
import com.auctionuet.server.service.WalletService;
import com.auctionuet.server.event.BidEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Lazy;
import com.auctionuet.server.repository.BidRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BidServiceImpl implements BidService {
    private static final int AUTO_BATCH = 50;

    private final Map<String, LiveAuction> live = new ConcurrentHashMap<>();
    private final ReentrantLock lock = new ReentrantLock();
    /** Mỗi phiên chỉ một worker react auto-bid tại một thời điểm. */
    private final Set<String> autoWorkers = ConcurrentHashMap.newKeySet();
    private final WalletService walletService;
    private final AuctionService auctionService;
    private final BidEventPublisher publisher;
    private final BidRepository bidRepository;
    private final Map<String, AutoBidConfig> autoBids = new ConcurrentHashMap<>();

    public BidServiceImpl(WalletService walletService, @Lazy AuctionService auctionService,
                          BidEventPublisher publisher, BidRepository bidRepository) {
        this.walletService = walletService;
        this.auctionService = auctionService;
        this.publisher = publisher;
        this.bidRepository = bidRepository;
    }

    @Override
    public Bid placeBid(String auctionId, String bidderId, double amount)
            throws AuctionClosedException, InvalidBidException {
        Bid bid;
        LiveAuction auction;
        lock.lock();
        try {
            auction = requireRunning(auctionId);
            validateBidder(auction, bidderId);
            validateAmount(auction, amount);
            ensureDeposit(auction, bidderId);
            bid = acceptBid(auction, bidderId, amount, "MANUAL");
        } finally {
            lock.unlock();
        }
        applyAntiSniping(auction);
        publisher.publishBidPlaced(bid);
        reactAutoBids(auctionId);
        return bid;
    }

    private void ensureDeposit(LiveAuction auction, String bidderId) throws InvalidBidException {
        double deposit = resolveDeposit(auction);
        try {
            walletService.holdDeposit(bidderId, auction.getId(), deposit);
        } catch (IllegalStateException e) {
            if ("Đã giữ cọc cho phiên này".equals(e.getMessage())) {
                return;
            }
            throw new InvalidBidException(e.getMessage());
        }
    }

    private double resolveDeposit(LiveAuction auction) {
        double deposit = auction.getDepositAmount();
        if (deposit <= 0) {
            throw new IllegalStateException("Phiên chưa cấu hình tiền cọc");
        }
        return deposit;
    }

    private LiveAuction requireRunning(String auctionId) throws AuctionClosedException {
        LiveAuction auction = live.get(auctionId);
        if (auction == null || !"RUNNING".equals(auction.getStatus())) {
            throw new AuctionClosedException("Phiên đã đóng hoặc không hợp lệ");
        }
        if (auction.getEndTime() != null && !LocalDateTime.now().isBefore(auction.getEndTime())) {
            throw new AuctionClosedException("Phiên đã hết thời gian.");
        }
        return auction;
    }

    private void validateBidder(LiveAuction auction, String bidderId) throws InvalidBidException {
        if (bidderId == null || bidderId.isBlank()) {
            throw new InvalidBidException("bidderId không hợp lệ");
        }
        if (bidderId.equals(auction.getSellerId())) {
            throw new InvalidBidException("Seller không được tự đặt giá");
        }
        // Không cho cùng người đặt 2 lần liên tiếp khi đã có leader
        if (auction.getTotalBids() > 0 && bidderId.equals(auction.getCurrentLeaderId())) {
            throw new InvalidBidException("Bạn đang dẫn đầu, hãy chờ người khác đặt giá trước");
        }
    }

    private void validateAmount(LiveAuction auction, double amount) throws InvalidBidException {
        double min = minAllowed(auction);
        if (amount < min) {
            throw new InvalidBidException(lowBidMessage(auction, min));
        }
    }

    private String lowBidMessage(LiveAuction auction, double min) {
        if (auction.getTotalBids() == 0) {
            return "Giá phải >= " + min;
        }
        return "Giá phải >= " + min
                + " (bước nhảy tối thiểu " + auctionIncrement(auction) + ")";
    }

    /** Bước tối thiểu của phiên (không dùng bước cá nhân). */
    private double minAllowed(LiveAuction auction) {
        if (auction.getTotalBids() == 0) {
            return auction.getStartingPrice();
        }
        return auction.getCurrentPrice() + auctionIncrement(auction);
    }

    private double auctionIncrement(LiveAuction auction) {
        return Math.max(1, auction.getBidIncrement());
    }

    /**
     * Giá auto đề xuất: max(bước phiên, bước cá nhân) cộng vào giá hiện tại,
     * không vượt trần; vẫn phải >= mức tối thiểu phiên.
     */
    double offerAmount(LiveAuction auction, AutoBidConfig cfg) {
        if (auction == null || cfg == null) {
            return Double.NaN;
        }
        double auctionInc = auctionIncrement(auction);
        double step = Math.max(auctionInc, Math.max(1, cfg.getIncrement()));
        if (auction.getTotalBids() == 0) {
            double first = Math.min(cfg.getMaxBid(), auction.getStartingPrice());
            return first >= auction.getStartingPrice() ? first : Double.NaN;
        }
        double minimum = auction.getCurrentPrice() + auctionInc;
        double preferred = auction.getCurrentPrice() + step;
        double offer = Math.min(cfg.getMaxBid(), preferred);
        return offer + 1e-9 >= minimum ? offer : Double.NaN;
    }

    private Bid acceptBid(LiveAuction auction, String bidderId, double amount, String bidType)
            throws AuctionClosedException, InvalidBidException {
        Bid bid = new Bid(UUID.randomUUID().toString(), auction.getId(), bidderId, amount, LocalDateTime.now());
        bid.setBidType(bidType == null || bidType.isBlank() ? "MANUAL" : bidType);
        auction.addBid(bid);
        bidRepository.save(bid);
        syncLiveToStore(auction);
        return bid;
    }

    private void syncLiveToStore(LiveAuction liveAuction) {
        Auction stored = AuctionManager.getInstance().getStore().get(liveAuction.getId());
        if (stored == null) {
            return;
        }
        stored.setCurrentPrice(liveAuction.getCurrentPrice());
        stored.setCurrentLeaderId(liveAuction.getCurrentLeaderId());
        stored.setEndTime(liveAuction.getEndTime());
    }

    private void applyAntiSniping(LiveAuction auction) {
        int window = auction.getAntiSnipingWindowSeconds();
        int extension = auction.getAntiSnipingExtensionSeconds();
        if (window <= 0 || extension <= 0 || auction.getEndTime() == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = auction.getEndTime();
        if (now.isBefore(end.minusSeconds(window))) {
            return;
        }
        LocalDateTime newEndTime = end.plusSeconds(extension);
        auction.setEndTime(newEndTime);
        auctionService.updateEndTime(auction.getId(), newEndTime);
        syncLiveToStore(auction);
        publisher.publishAuctionExtended(auction.getId(), newEndTime, extension);
    }

    private static String autoKey(String auctionId, String userId) {
        return auctionId + ":" + userId;
    }

    /**
     * Xử lý auto-bid đơn luồng theo phiên: mỗi lần chỉ 1 bid,
     * lô AUTO_BATCH và tiếp tục nếu còn ứng viên hợp lệ.
     */
    private void reactAutoBids(String auctionId) {
        if (!autoWorkers.add(auctionId)) {
            return;
        }
        try {
            drainAutoBids(auctionId);
        } finally {
            autoWorkers.remove(auctionId);
        }
    }

    private void drainAutoBids(String auctionId) {
        while (true) {
            int placed = runAutoBatch(auctionId);
            if (placed < AUTO_BATCH) {
                return;
            }
        }
    }

    private int runAutoBatch(String auctionId) {
        int placed = 0;
        for (int i = 0; i < AUTO_BATCH; i++) {
            Bid auto = tryOneAutoBid(auctionId);
            if (auto == null) {
                break;
            }
            placed++;
            LiveAuction liveAuction = live.get(auctionId);
            if (liveAuction != null) {
                applyAntiSniping(liveAuction);
            }
            publisher.publishBidPlaced(auto);
        }
        return placed;
    }

    private Bid tryOneAutoBid(String auctionId) {
        lock.lock();
        try {
            LiveAuction auction = live.get(auctionId);
            if (auction == null || !"RUNNING".equals(auction.getStatus())) {
                return null;
            }
            if (auction.getEndTime() != null && !LocalDateTime.now().isBefore(auction.getEndTime())) {
                return null;
            }
            AutoBidConfig cfg = pickAutoBidder(auction);
            if (cfg == null) {
                return null;
            }
            double amount = offerAmount(auction, cfg);
            if (Double.isNaN(amount)) {
                return null;
            }
            ensureDeposit(auction, cfg.getUserId());
            return acceptBid(auction, cfg.getUserId(), amount, "AUTO");
        } catch (AuctionClosedException | InvalidBidException e) {
            return null;
        } finally {
            lock.unlock();
        }
    }

    /** Chọn challenger không phải leader, có thể offer, ưu tiên trần cao hơn. */
    private AutoBidConfig pickAutoBidder(LiveAuction auction) {
        String leaderId = auction.getCurrentLeaderId();
        AutoBidConfig best = null;
        for (AutoBidConfig cfg : autoBids.values()) {
            if (!auction.getId().equals(cfg.getAuctionId())) {
                continue;
            }
            if (leaderId != null && cfg.getUserId().equals(leaderId)) {
                continue;
            }
            if (Double.isNaN(offerAmount(auction, cfg))) {
                continue;
            }
            if (best == null || cfg.getMaxBid() > best.getMaxBid()
                    || (cfg.getMaxBid() == best.getMaxBid()
                    && cfg.getIncrement() > best.getIncrement())) {
                best = cfg;
            }
        }
        return best;
    }

    @Override
    public List<Bid> getBidHistory(String auctionId) {
        List<Bid> fromDisk = bidRepository.findByAuctionId(auctionId);
        if (!fromDisk.isEmpty()) {
            return chronological(fromDisk);
        }
        lock.lock();
        try {
            LiveAuction auction = live.get(auctionId);
            if (auction == null) {
                return List.of();
            }
            return chronological(auction.getBidHistory());
        } finally {
            lock.unlock();
        }
    }

    private static List<Bid> chronological(List<Bid> bids) {
        List<Bid> ordered = new ArrayList<>(bids);
        ordered.sort(Comparator
                .comparing(Bid::getTimestamp, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingDouble(Bid::getAmount)
                .thenComparing(b -> b.getId() != null ? b.getId() : ""));
        return List.copyOf(ordered);
    }

    @Override
    public void registerLive(LiveAuction auction) {
        if (auction == null || auction.getId() == null || auction.getId().isBlank()) {
            throw new IllegalArgumentException("auction không hợp lệ");
        }
        lock.lock();
        try {
            live.put(auction.getId(), auction);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void unregisterLive(String auctionId) {
        lock.lock();
        try {
            live.remove(auctionId);
            autoBids.entrySet().removeIf(e -> e.getKey().startsWith(auctionId + ":"));
            autoWorkers.remove(auctionId);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void setAutoBid(String auctionId, String userId, double maxBid, double increment) {
        if (auctionId == null || auctionId.isBlank() || userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("auctionId/userId không hợp lệ");
        }
        if (maxBid <= 0 || increment <= 0) {
            throw new IllegalArgumentException("maxBid và increment phải > 0");
        }
        lock.lock();
        try {
            LiveAuction auction = requireRunning(auctionId);
            if (userId.equals(auction.getSellerId())) {
                throw new IllegalArgumentException("Seller không được auto-bid");
            }
            autoBids.put(autoKey(auctionId, userId),
                    new AutoBidConfig(auctionId, userId, maxBid, increment));
        } catch (AuctionClosedException e) {
            throw new IllegalStateException(e.getMessage());
        } finally {
            lock.unlock();
        }
        reactAutoBids(auctionId);
    }

    @Override
    public void cancelAutoBid(String auctionId, String userId) {
        autoBids.remove(autoKey(auctionId, userId));
    }

    @Override
    public AutoBidConfig checkAutoBid(String auctionId, String userId) {
        return autoBids.get(autoKey(auctionId, userId));
    }

    @Override
    public boolean canAutoRespond(String auctionId, String userId) {
        lock.lock();
        try {
            AutoBidConfig cfg = autoBids.get(autoKey(auctionId, userId));
            LiveAuction auction = live.get(auctionId);
            if (cfg == null || auction == null) {
                return false;
            }
            if (userId.equals(auction.getCurrentLeaderId())) {
                return false;
            }
            return !Double.isNaN(offerAmount(auction, cfg));
        } finally {
            lock.unlock();
        }
    }
}
