-- Cột giao hàng trên phiên (ddl-auto thường tự tạo; script dự phòng).
ALTER TABLE auctions ADD COLUMN IF NOT EXISTS delivery_recipient_name VARCHAR(255) NULL;
ALTER TABLE auctions ADD COLUMN IF NOT EXISTS delivery_address VARCHAR(512) NULL;
ALTER TABLE auctions ADD COLUMN IF NOT EXISTS delivery_phone VARCHAR(64) NULL;
ALTER TABLE auctions ADD COLUMN IF NOT EXISTS delivered_at TIMESTAMP NULL;
