/**
 * Observer lắng nghe sự kiện đấu giá phía server: có bid mới, phiên kết thúc,
 * hoặc phiên được gia hạn do anti-sniping (endTime bị cộng thêm).
 */
package com.auctionuet.server.event;

import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;

import java.time.LocalDateTime;

// Observer: bất kỳ class nào muốn được báo khi có sự kiện đấu giá thì implements interface này
public interface BidEventListener {
    void onBidPlaced(Bid bid);// có lượt đặt giá mới
    void onAuctionFinished(Auction auction);// phiên đã kết thúc (có/không người thắng)
    /** Anti-sniping: endTime vừa bị cộng thêm extensionSeconds. */
    void onAuctionExtended(String auctionId, LocalDateTime newEndTime, int extensionSeconds);
    void onAuctionStarted(Auction auction);// phiên vừa chuyển RUNNING
    void onAuctionCanceled(String auctionId, String reason, LocalDateTime canceledAt);
}
