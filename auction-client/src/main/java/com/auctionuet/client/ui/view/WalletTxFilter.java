package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Lọc / đếm giao dịch ví theo loại và tên phiên. */
final class WalletTxFilter {
    static final WalletTxFilter ALL = new WalletTxFilter(null, "Tất cả");
    static final WalletTxFilter[] VALUES = {
            ALL,
            of(TransactionType.DEPOSIT, "Nạp tiền"),
            of(TransactionType.WITHDRAW, "Rút tiền"),
            of(TransactionType.HOLD, "Đặt cọc"),
            of(TransactionType.REFUND, "Hoàn cọc"),
            of(TransactionType.PAYMENT, "Thanh toán")
    };

    private final TransactionType type;
    private final String label;

    private WalletTxFilter(TransactionType type, String label) {
        this.type = type;
        this.label = label;
    }

    private static WalletTxFilter of(TransactionType type, String label) {
        return new WalletTxFilter(type, label);
    }

    boolean matchesType(TransactionDTO tx) {
        return type == null || (tx != null && tx.getType() == type);
    }

    String chipText(int count) {
        return label + " (" + count + ")";
    }

    static int count(List<TransactionDTO> txs, WalletTxFilter filter) {
        if (txs == null || filter == null) {
            return 0;
        }
        int total = 0;
        for (TransactionDTO tx : txs) {
            if (filter.matchesType(tx)) {
                total++;
            }
        }
        return total;
    }

    static double sumAmount(List<TransactionDTO> txs, TransactionType type) {
        if (txs == null || type == null) {
            return 0;
        }
        double sum = 0;
        for (TransactionDTO tx : txs) {
            if (tx != null && tx.getType() == type) {
                sum += tx.getAmount();
            }
        }
        return sum;
    }

    /** Khớp tên phiên đã tra, mô tả, hoặc auctionId. */
    static boolean matchesAuctionKeyword(
            TransactionDTO tx,
            String keyword,
            Map<String, String> auctionTitles) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        if (tx == null) {
            return false;
        }
        String key = keyword.trim().toLowerCase(Locale.ROOT);
        String title = auctionTitle(tx, auctionTitles).toLowerCase(Locale.ROOT);
        String desc = tx.getDescription() != null ? tx.getDescription().toLowerCase(Locale.ROOT) : "";
        String id = tx.getAuctionId() != null ? tx.getAuctionId().toLowerCase(Locale.ROOT) : "";
        return title.contains(key) || desc.contains(key) || id.contains(key);
    }

    private static String auctionTitle(TransactionDTO tx, Map<String, String> titles) {
        if (tx.getAuctionId() == null) {
            return "";
        }
        String title = titles != null ? titles.get(tx.getAuctionId()) : null;
        return title != null ? title : "";
    }
}
