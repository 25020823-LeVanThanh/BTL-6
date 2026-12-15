// Observer mẫu: in log khi có bid/phiên xong — dùng test; sau thay bằng push socket (Người 4)
package com.auctionuet.server.event;

import com.auctionuet.server.model.Auction;
import com.auctionuet.server.model.Bid;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ConsoleBidListener implements BidEventListener {
    @Override
    public void onBidPlaced(Bid bid){
        System.out.println("[Observer] bid mới auction=" + bid.getAuctionId()
                + " bidder=" + bid.getBidderId()
                + " amount=" + bid.getAmount());
    }

    @Override
    public void onAuctionFinished(Auction auction) {
        System.out.println("[Observer] phiên xong id=" + auction.getId()
                + " winner=" + auction.getWinnerId()
                + " price=" + auction.getCurrentPrice());
    }
    @Override
    public void onAuctionExtended(String auctionId, LocalDateTime newEndTime, int extensionSeconds) {
        System.out.println("[Observer] anti-sniping auction=" + auctionId
                + " +" + extensionSeconds + "s newEndTime=" + newEndTime);
    }
    @Override
    public void onAuctionStarted(Auction auction) {
        System.out.println("[Observer] phiên start id=" + auction.getId()
                + " endTime=" + auction.getEndTime());
    }
    @Override
    public void onAuctionCanceled(String auctionId, String reason, LocalDateTime canceledAt) {
        System.out.println("[Observer] phiên hủy id=" + auctionId
                + " reason=" + reason
                + " at=" + canceledAt);
    }
}
