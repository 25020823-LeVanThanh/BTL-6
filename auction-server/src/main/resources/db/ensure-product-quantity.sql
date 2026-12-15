-- Đảm bảo cột số lượng tồn tại (chạy nếu ddl-auto chưa tạo được).
ALTER TABLE products
    ADD COLUMN IF NOT EXISTS quantity INT NOT NULL DEFAULT 1;
