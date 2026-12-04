/**
 * DTO response chứa cấu hình auto bid của người dùng: status, maxBid, increment và protectedUntil.
 * Server trả về cho client (CHECK_AUTO_BID) để hiển thị trên giao diện; không cần validate.
 */
package com.auctionuet.protocol.dto.response.bid;

import com.auctionuet.protocol.enums.AutoBidStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoBidConfigDTO {
    private AutoBidStatus status;
    private double maxBid;
    private double increment;
    private double protectedUntil;
}
