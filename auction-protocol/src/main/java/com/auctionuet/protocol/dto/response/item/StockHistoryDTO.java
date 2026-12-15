package com.auctionuet.protocol.dto.response.item;

import com.auctionuet.protocol.enums.StockChangeType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Một lần thêm hoặc rút số lượng cho vật phẩm. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StockHistoryDTO {
    private String id;
    private String itemId;
    private int quantity;
    private StockChangeType changeType;
    private LocalDateTime createdAt;
}
