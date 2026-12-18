//thông tin và quản lý về phiên đấu giá

package com.auctionuet.server.model;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "auctions")
@Setter
@Getter
public class    Auction{
    @Id
    @Column(nullable = false, length = 64)
    private String id;//Mã phiên (auctionId ở Bid/Transaction trỏ về đây)
    private String productId;//Đấu sản phẩm nào
    private String sellerId;//Ai đăng phiên
    private double startingPrice;//Giá khởi điểm
    private double currentPrice;//Giá cao nhất hiện tại
    private double bidIncrement;//Bước giá tối thiểu
    private double depositAmount;//Tiền cọc bắt buộc khi vào phiên
    private String currentLeaderId;//Ai đang dẫn đầu
    private String winnerId;//Ai thắng khi đóng(đang chạy =null)
    private String status;//OPEN / RUNNING / FINISHED / PAID / CANCELED
    private LocalDateTime startTime;// mở
    private LocalDateTime endTime;//đóng
    private String title;//tiêu đề
    private String description;//mô tả
    /*
    * anti-sniping
    */
    private int antiSnipingWindowSeconds;   // còn ≤ N giây cuối thì kích hoạt
    private int antiSnipingExtensionSeconds; // cộng thêm bao nhiêu giây
    @Column(nullable = false, columnDefinition = "INT NOT NULL DEFAULT 1")
    private int quantity = 1;               // Số lượng bán trong phiên
    private LocalDateTime paymentDeadlineAt;
    private LocalDateTime paidAt;
    private String deliveryRecipientName;
    private String deliveryAddress;
    private String deliveryPhone;
    private LocalDateTime deliveredAt;
    private String canceledReason;
    private String canceledByUserId;
    private LocalDateTime canceledAt;

    public Auction(){}
    public Auction(String id,String productId,String sellerId,double startingPrice,double currentPrice,double bidIncrement
            ,String currentLeaderId,String winnerId,String status,LocalDateTime startTime,LocalDateTime endTime){
        this.id = id;
        this.productId = productId;
        this.sellerId = sellerId;
        this.startingPrice = startingPrice;
        this.currentPrice = currentPrice;
        this.bidIncrement = bidIncrement;
        this.currentLeaderId = currentLeaderId;
        this.winnerId = winnerId;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
    }
}