/* VAI TRÒ FILE:
- Biểu diễn trạng thái phê duyệt vật phẩm của Admin trong hệ thống đấu giá.
- Phân biệt ItemApprovalStatus và ProductStatus:
                  |             ItemApprovalStatus               |               ProductStatus
-------------------------------------------------------------------------------------------------------------
     Mục đích     |            Quản lý kiểm duyệt                |        Quản lý vòng đời sản phẩm
  Các trạng thái  |      APPROVED (được Admin chấp thuận)        | ACTIVE (Sản phẩm đang ở trạng thái hoạt động)
                  |  REJECTED (bị từ chối phê duyệt bởi Admin)   |           SOLD (Sản phẩm đã bán)
                  |          PENDING (Chờ Admin duyệt)           |     PENDING (Sản phẩm đang chờ duyệt)
                  |                                              |         CANCELLED (Sản phẩm bị hủy)
    -> 1 sản phẩm đã bán có thể mang 2 trạng thái: ItemApprovalStatus.APPROVED
                                                   ProductStatus.SOLD
 */
package com.auctionuet.protocol.enums;

public enum ItemApprovalStatus {
    PENDING,
    APPROVED,
    REJECTED
}
