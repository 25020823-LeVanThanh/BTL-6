/**
 * DTO response mô tả một phiên đấu giá: thông tin chung, thời gian, giá, thanh toán, huỷ phiên,
 * cấu hình anti-sniping, cùng seller, winner, item và currentHighestBid.
 * Server trả về cho client; có 2 constructor tiện dụng (13 và 19 tham số).
 */
package com.auctionuet.protocol.dto.response.auction;

import com.auctionuet.protocol.dto.response.bid.BidDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.AuctionStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AuctionDTO {
    private String id;
    private String title;
    private String description;
    private AuctionStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private double currentPrice;
    private double startingPrice;
    private double bidIncrement;
    private double depositAmount;
    private LocalDateTime paymentDeadlineAt;
    private LocalDateTime paidAt;
    private String deliveryRecipientName;
    private String deliveryAddress;
    private String deliveryPhone;
    private LocalDateTime deliveredAt;
    private String canceledReason;
    private String canceledByUserId;
    private LocalDateTime canceledAt;
    private boolean currentUserDeposited;
    private int antiSnipingWindowSeconds;
    private int antiSnipingExtensionSeconds;
    private int quantity = 1;
    private UserDTO seller;
    private UserDTO winner;
    private ItemDTO item;
    private BidDTO currentHighestBid;

    /** Ctor ngắn — AuctionViewFilterTest */
    public AuctionDTO(
            String id,
            ItemDTO item,
            UserDTO seller,
            UserDTO winner,
            BidDTO currentHighestBid,
            double currentPrice,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            AuctionStatus status,
            int antiSnipingWindowSeconds,
            int antiSnipingExtensionSeconds) {
        this(
                id, item, seller, winner, currentHighestBid, currentPrice,
                title, description, startTime, endTime,
                null, null, status,
                antiSnipingWindowSeconds, antiSnipingExtensionSeconds,
                0, false, null, null, null);
    }

    /** Ctor dài — PaymentControllerTest */
    public AuctionDTO(
            String id,
            ItemDTO item,
            UserDTO seller,
            UserDTO winner,
            BidDTO currentHighestBid,
            double currentPrice,
            String title,
            String description,
            LocalDateTime startTime,
            LocalDateTime endTime,
            LocalDateTime paymentDeadlineAt,
            LocalDateTime paidAt,
            AuctionStatus status,
            int antiSnipingWindowSeconds,
            int antiSnipingExtensionSeconds,
            double depositAmount,
            boolean currentUserDeposited,
            String canceledReason,
            String canceledByUserId,
            LocalDateTime canceledAt) {
        this.id = id;
        this.item = item;
        this.seller = seller;
        this.winner = winner;
        this.currentHighestBid = currentHighestBid;
        this.currentPrice = currentPrice;
        this.title = title;
        this.description = description;
        this.startTime = startTime;
        this.endTime = endTime;
        this.paymentDeadlineAt = paymentDeadlineAt;
        this.paidAt = paidAt;
        this.status = status;
        this.antiSnipingWindowSeconds = antiSnipingWindowSeconds;
        this.antiSnipingExtensionSeconds = antiSnipingExtensionSeconds;
        this.depositAmount = depositAmount;
        this.currentUserDeposited = currentUserDeposited;
        this.canceledReason = canceledReason;
        this.canceledByUserId = canceledByUserId;
        this.canceledAt = canceledAt;
    }
}