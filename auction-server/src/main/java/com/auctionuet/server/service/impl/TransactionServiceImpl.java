// thực hiện các phương thức xử lý logic nghiệp vụ liên quan đến quản lý giao dịch ra giá (BidTransaction)
package com.auctionuet.server.service.impl;

import com.auctionuet.server.service.TransactionService;
import com.auctionuet.server.model.BidTransaction;
import org.springframework.stereotype.Service;
import com.auctionuet.server.repository.TransactionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class TransactionServiceImpl implements TransactionService {
	private static final Set<String> ALLOWED_TYPES = Set.of("DEPOSIT", "WITHDRAW", "HOLD", "REFUND", "PAYMENT");
	private final TransactionRepository transactionRepository;

	public TransactionServiceImpl(TransactionRepository transactionRepository) {
		this.transactionRepository = transactionRepository;
	}

    @Override
    public BidTransaction record(String bidId, String userId, String auctionId, double amount, String type) {
        requireUser(userId);
        requireType(type);
        requirePositive(amount);
        BidTransaction tx= new BidTransaction(UUID.randomUUID().toString(),bidId,userId,auctionId,amount,type,LocalDateTime.now());
        return transactionRepository.save(tx);
    }

    @Override
    public List<BidTransaction> findByUser(String userId) {
        requireUser(userId);
        return transactionRepository.findByUserId(userId);
    }

    @Override
    public List<BidTransaction> findByAuctionId(String auctionId) {
        requireAuctionId(auctionId);
        return transactionRepository.findByAuctionId(auctionId);
    }

	@Override
	public List<BidTransaction> listAll() {
		return transactionRepository.findAll();
	}

    private void requireAuctionId(String auctionId) {
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
    }
    private void requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId không hợp lệ");
        }
    }
    private void requireType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("type không hợp lệ");
        }
        if(!ALLOWED_TYPES.contains(type)) {
            throw new IllegalArgumentException("type không được hỗ trợ:" + type);
        }
    }
    private void requirePositive(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount phải lớn hơn 0");
        }
    }
}
