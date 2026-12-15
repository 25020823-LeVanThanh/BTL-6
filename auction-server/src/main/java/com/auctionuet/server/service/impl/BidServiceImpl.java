//giải quyết các bài toán kỹ thuật cốt lõi của một hệ thống đấu giá thời gian thực
package com.auctionuet.server.service.impl;

import com.auctionuet.server.exception.AuctionClosedException;
import com.auctionuet.server.exception.InvalidBidException;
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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class BidServiceImpl implements BidService {
    private final Map<String,LiveAuction> live=new ConcurrentHashMap<>();
    private final ReentrantLock lock=new ReentrantLock();
    private final WalletService walletService;
    private final AuctionService auctionService;
    private final BidEventPublisher publisher;
    private final BidRepository bidRepository;
    private final Map<String, AutoBidConfig> autoBids = new ConcurrentHashMap<>();

    public BidServiceImpl(WalletService walletService, @Lazy AuctionService auctionService,
                          BidEventPublisher publisher, BidRepository bidRepository) {
        this.walletService = walletService;
        this.auctionService = auctionService;
        this.publisher=publisher;
        this.bidRepository=bidRepository;
    }

    @Override
    public Bid placeBid(String auctionId,String bidderId, double amount) throws AuctionClosedException, InvalidBidException {
        Bid bid;
        LiveAuction auction;
        lock.lock();
        try{
            auction=requireRunning(auctionId);
            validateBidder(auction, bidderId);
            validateAmount(auction, amount);
            ensureDeposit(auction, bidderId);
            bid = acceptBid(auction, bidderId, amount,"MANUAL");
        }finally {
            lock.unlock();
        }
        applyAntiSniping(auction);// bỏ ra ngoài tránh tình trạng deadlock
        publisher.publishBidPlaced(bid);//Observer
        reactAutoBids(auctionId);
        return bid;
    }
    //Thực hiện nghiệp vụ phong tỏa tiền cọc và xử lý các tình huống ngoại lệ từ ví
    private void ensureDeposit(LiveAuction auction,String bidderId) throws InvalidBidException {
        double deposit=resolveDeposit(auction);
        try{
            walletService.holdDeposit(bidderId,auction.getId(),deposit);
        }catch (IllegalStateException e){
            if("Đã giữ cọc cho phiên này".equals(e.getMessage())){
                return; // đã cọc rồi → OK
            }
            throw new InvalidBidException(e.getMessage());// ví dụ: số dư không đủ
        }
    }
    // kiểm tra tiền cọc
    private double resolveDeposit(LiveAuction auction) {
        double deposit = auction.getDepositAmount();
        if (deposit <= 0) {
            throw new IllegalStateException("Phiên chưa cấu hình tiền cọc");
        }
        return deposit;
    }
    // kiểm tra phiên
    private LiveAuction requireRunning(String auctionId)throws AuctionClosedException{
        LiveAuction auction = live.get(auctionId);
        if(auction==null || !"RUNNING".equals(auction.getStatus())){
            throw new AuctionClosedException("Phiên đã đóng hoặc không hợp lệ");
        }
        if(auction.getEndTime() !=null && !LocalDateTime.now().isBefore(auction.getEndTime())){
            throw new AuctionClosedException("Phiên đã hết thời gian.");
        }
        return auction;
    }
    //Kiểm tra tư cách người đặt giá
    private void validateBidder(LiveAuction auction,String bidderId) throws InvalidBidException{
        if(bidderId==null || bidderId.isBlank()){
            throw new InvalidBidException("bidderId không hợp lệ");
        }
        if(bidderId.equals(auction.getSellerId())){
            throw new InvalidBidException("Seller không được tự đặt giá");
        }
    }
    //Tính toán và kiểm tra mức giá tối thiểu
    private void validateAmount(LiveAuction auction,double amount) throws InvalidBidException{
        double min= minAllowed(auction);
        if(amount<min){
            throw new InvalidBidException("Giá phải >= " + min);
        }
    }
    private double minAllowed(LiveAuction auction){
        if(auction.getTotalBids()==0){
            return auction.getStartingPrice();// nếu chưa có ai đặt giá thì lấy giá min bằng giá khởi điểm
        }
        return auction.getCurrentPrice()+ auction.getBidIncrement();
    }
    private Bid acceptBid(LiveAuction auction, String bidderId, double amount, String bidType)
            throws AuctionClosedException, InvalidBidException {
        Bid bid = new Bid(UUID.randomUUID().toString(), auction.getId(), bidderId, amount, LocalDateTime.now());
        bid.setBidType(bidType == null || bidType.isBlank() ? "MANUAL" : bidType);
        auction.addBid(bid);
        bidRepository.save(bid);
        return bid;
    }

    /** Bid trong cửa sổ cuối → cộng extension vào endTime (khớp client 60/120). */
    private void applyAntiSniping(LiveAuction auction){
        int window=auction.getAntiSnipingWindowSeconds();
        int extension=auction.getAntiSnipingExtensionSeconds();
        if (window <= 0 || extension <= 0 || auction.getEndTime() == null) {
            return; // tắt anti-sniping
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = auction.getEndTime();
        // còn lại <= window giây?
        if(now.isBefore(end.minusSeconds(window))){
            return; // còn sớm, chưa vào cửa sổ
        }
        LocalDateTime newEndTime = end.plusSeconds(extension);
        auction.setEndTime(newEndTime);
        auctionService.updateEndTime(auction.getId(), newEndTime);
        publisher.publishAuctionExtended(auction.getId(), newEndTime, extension);
    }
    private static String autoKey(String auctionId, String userId) {
        return auctionId + ":" + userId;
    }
    /** Sau bid thủ công: các auto-bid còn hiệu lực lần lượt đáp giá. */
    private void reactAutoBids(String auctionId) {
        for (int i = 0; i < 20; i++) { // chặn vòng vô hạn
            Bid auto = tryOneAutoBid(auctionId);
            if (auto == null) {
                return;
            }
            applyAntiSniping(live.get(auctionId));
            publisher.publishBidPlaced(auto);
        }
    }
    private Bid tryOneAutoBid(String auctionId) {
        lock.lock();
        try {
            LiveAuction auction = live.get(auctionId);
            if (auction == null || !"RUNNING".equals(auction.getStatus())) {
                return null;
            }
            AutoBidConfig cfg = pickAutoBidder(auction);
            if (cfg == null) {
                return null;
            }
            double amount = minAllowed(auction);
            if (amount > cfg.getMaxBid()) {
                return null;
            }
            ensureDeposit(auction, cfg.getUserId());
            return acceptBid(auction, cfg.getUserId(), amount,"AUTO");
        } catch (AuctionClosedException | InvalidBidException e) {
            return null; // hết giờ / hết tiền cọc → bỏ lượt
        } finally {
            lock.unlock();
        }
    }
    private AutoBidConfig pickAutoBidder(LiveAuction auction) {
        String leaderId = auction.getCurrentLeaderId();
        double min = minAllowed(auction);
        AutoBidConfig best = null;
        for (AutoBidConfig cfg : autoBids.values()) {
            if (!auction.getId().equals(cfg.getAuctionId())) {
                continue;
            }
            if (cfg.getUserId().equals(leaderId)) {
                continue; // đang dẫn → PROTECTING, không tự bid thêm
            }
            if (cfg.getMaxBid() < min) {
                continue; // INEFFECTIVE với mức tiếp theo
            }
            if (best == null || cfg.getMaxBid() > best.getMaxBid()) {
                best = cfg; // trần cao hơn thắng proxy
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

    /** Cũ → mới: timestamp, rồi amount, rồi id (ổn định khi trùng giây). */
    private static List<Bid> chronological(List<Bid> bids) {
        List<Bid> ordered = new ArrayList<>(bids);
        ordered.sort(Comparator
                .comparing(Bid::getTimestamp, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingDouble(Bid::getAmount)
                .thenComparing(b -> b.getId() != null ? b.getId() : ""));
        return List.copyOf(ordered);
    }
    @Override
    public void registerLive(LiveAuction auction){
        if(auction==null||auction.getId()==null||auction.getId().isBlank()){
            throw new IllegalArgumentException("auction không hợp lệ");
        }
        lock.lock();
        try{
            live.put(auction.getId(), auction);
        }finally {
            lock.unlock();
        }
    }
    @Override
    public void unregisterLive(String auctionId){
        lock.lock();
        try{
            live.remove(auctionId);
            autoBids.entrySet().removeIf(e -> e.getKey().startsWith(auctionId + ":"));
        }finally {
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
            LiveAuction auction = requireRunning(auctionId); // ném AuctionClosedException → bọc lại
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
}
