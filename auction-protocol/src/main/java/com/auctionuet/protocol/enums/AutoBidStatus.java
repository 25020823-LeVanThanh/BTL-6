package com.auctionuet.protocol.enums;

public enum AutoBidStatus {
    PROTECTING,  // đang dẫn đầu, bảo vệ tới trần
    ACTIVE,      // đang chờ / sẽ tự bid
    INEFFECTIVE  // giá đã vượt trần auto-bid
}
