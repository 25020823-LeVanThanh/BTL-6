-- Đảm bảo cột loại thay đổi tồn kho (IN/OUT).
ALTER TABLE stock_history
    ADD COLUMN IF NOT EXISTS change_type VARCHAR(16) NULL DEFAULT 'IN';
