package com.auctionuet.protocol.dto.request.user;
import com.auctionuet.protocol.dto.ValidatableDTO;
public class UpdateProfileRequestDTO implements ValidatableDTO{
    private String username;
    private String currentPassword;
    private String newPassword;
    private String fullName;
    private String email;

    public UpdateProfileRequestDTO() {
    }

    public UpdateProfileRequestDTO(String username, String currentPassword, String newPassword) {
        this.username = username;
        this.currentPassword = currentPassword;
        this.newPassword = newPassword;
    }
    @Override
    public void validate() {
        // Phải có ít nhất một thông tin cần cập nhật
        boolean hasPasswordChange = (newPassword != null && !newPassword.trim().isEmpty());
        boolean hasProfileChange = (username != null && !username.trim().isEmpty())
                || (fullName != null && !fullName.trim().isEmpty())
                || (email != null && !email.trim().isEmpty());

        if (!hasPasswordChange && !hasProfileChange) {
            throw new IllegalArgumentException("No update information provided");
        }

        // Nếu đổi mật khẩu thì bắt buộc phải nhập mật khẩu hiện tại
        if (hasPasswordChange && (currentPassword == null || currentPassword.trim().isEmpty())) {
            throw new IllegalArgumentException("Current password is required to set a new password");
        }

        // Nếu có cập nhật email thì phải đúng định dạng
        if (email != null && !email.trim().isEmpty() && !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email");
        }
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
