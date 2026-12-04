/**
 * DTO response mô tả một lượt đặt giá: id, auctionId, amount, timestamp, bidder và bidType.
 * Server trả về cho client (lịch sử bid, cập nhật realtime); không cần validate.
 */
package com.auctionuet.protocol.dto.response.bid;

import com.auctionuet.protocol.dto.response.user.UserDTO;
import com.auctionuet.protocol.enums.BidType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BidDTO {
    private String id;
    private String auctionId;
    private double amount;
    private LocalDateTime timestamp;
    private UserDTO bidder;
    private BidType bidType;
}

