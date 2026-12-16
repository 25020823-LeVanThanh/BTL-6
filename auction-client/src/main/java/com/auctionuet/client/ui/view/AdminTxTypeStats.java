package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.transaction.TransactionDTO;
import com.auctionuet.protocol.enums.TransactionType;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Đếm giao dịch theo loại để vẽ pie + chú thích. */
final class AdminTxTypeStats {
	private static final SliceDef[] DEFS = {
			new SliceDef(
					TransactionType.DEPOSIT,
					AdminTxDisplay.typeText(TransactionType.DEPOSIT),
					Color.web("#3B82F6")
			),
			new SliceDef(
					TransactionType.WITHDRAW,
					AdminTxDisplay.typeText(TransactionType.WITHDRAW),
					Color.web("#F97316")
			),
			new SliceDef(
					TransactionType.HOLD,
					AdminTxDisplay.typeText(TransactionType.HOLD),
					Color.web("#14B8A6")
			),
			new SliceDef(
					TransactionType.REFUND,
					AdminTxDisplay.typeText(TransactionType.REFUND),
					Color.web("#EAB308")
			),
			new SliceDef(
					TransactionType.PAYMENT,
					AdminTxDisplay.typeText(TransactionType.PAYMENT),
					Color.web("#EC4899")
			)
	};

	private final List<Slice> slices;
	private final int total;

	private AdminTxTypeStats(List<Slice> slices, int total) {
		this.slices = List.copyOf(slices);
		this.total = total;
	}

	static AdminTxTypeStats from(List<TransactionDTO> transactions) {
		Map<TransactionType, Integer> counts = countByType(transactions);
		List<Slice> slices = new ArrayList<>(DEFS.length);
		int total = 0;
		for (SliceDef def : DEFS) {
			int count = counts.getOrDefault(def.type, 0);
			total += count;
			slices.add(new Slice(def.type, def.label, count, def.color));
		}
		return new AdminTxTypeStats(slices, total);
	}

	List<Slice> slices() {
		return slices;
	}

	int total() {
		return total;
	}

	int percentOf(Slice slice) {
		if (total <= 0 || slice == null) {
			return 0;
		}
		return (int) Math.round(100.0 * slice.count() / total);
	}

	private static Map<TransactionType, Integer> countByType(List<TransactionDTO> transactions) {
		Map<TransactionType, Integer> counts = new EnumMap<>(TransactionType.class);
		if (transactions == null) {
			return counts;
		}
		for (TransactionDTO tx : transactions) {
			if (tx == null || tx.getType() == null) {
				continue;
			}
			counts.merge(tx.getType(), 1, Integer::sum);
		}
		return counts;
	}

	record Slice(TransactionType type, String label, int count, Color color) {}

	private record SliceDef(TransactionType type, String label, Color color) {}
}
