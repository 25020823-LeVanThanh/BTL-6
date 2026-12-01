// VAI TRÒ CUẢ FILE: Đóng gói yêu cầu bật hoặc tắt chế độ xét duyệt vật phẩm mà Admin gửi đến Server
package com.auctionuet.protocol.dto.request.admin;

import com.auctionuet.protocol.dto.ValidatableDTO;

public class UpdateItemApprovalSettingsRequestDTO implements ValidatableDTO {
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public void validate() {
        if (enabled == null) {
            throw new IllegalArgumentException("Enabled must not be null");
        }
    }
}
