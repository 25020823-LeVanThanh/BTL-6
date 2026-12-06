// thật sự đổi số dư; khóa theo user để tránh 2 bid cùng lúc trừ sai tiền.
package com.auctionuet.server.service.impl;

import com.auctionuet.server.service.TransactionService;
import com.auctionuet.server.service.WalletService;
import org.springframework.stereotype.Service;
import com.auctionuet.server.model.Wallet;
import com.auctionuet.server.model.User;
import com.auctionuet.server.repository.UserRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class WalletServiceImpl implements WalletService {
	// số dư: User.wallet + UserRepository; holds: RAM đến hết phiên
	private final Map<String, Double> holds = new ConcurrentHashMap<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final TransactionService transactionService;
    private final UserRepository userRepository;

    public WalletServiceImpl(TransactionService transactionService,
                             UserRepository userRepository) {
        this.transactionService = transactionService;
        this.userRepository=userRepository;
    }

    @Override
    public double getBalance(String userId) {
        requireUser(userId);
        lock.lock();
        try{
            return requireWallet(userId).getBalance();
        }finally {
            lock.unlock();
        }
    }
    private Wallet requireWallet(String userId){
        User user= userRepository.findById(userId)
                .orElseThrow(()-> new IllegalArgumentException("Không tìm thấy user: " + userId));
        if(user.getWallet()==null){
            user.setWallet(new Wallet("W_"+userId,0.0));
        }
        return user.getWallet();
    }

    @Override
    public void deposit(String userId, double amount) {
        requireUser(userId);
        requirePositive(amount);
        lock.lock();
        try{
            addBalance(userId,amount);
        }finally {
            lock.unlock();
        }
        transactionService.record(null,userId,null,amount,"DEPOSIT");
    }
    @Override
    public void withdraw(String userId, double amount) {
        requireUser(userId);
        requirePositive(amount);
        lock.lock();
        try{
            subtractBalance(userId, amount);
        }finally {
            lock.unlock();
        }
        transactionService.record( null,userId,null,amount,"WITHDRAW");
    }

    @Override
    public void holdDeposit(String userId, String auctionId, double amount) {
        requireUser(userId);
        requireAuction(auctionId);
        requirePositive(amount);
        String key= holdKey(userId,auctionId);
        lock.lock();
        try{
            if(holds.containsKey(key)){
                throw new IllegalStateException("Đã giữ cọc cho phiên này");
            }
            subtractBalance(userId, amount);
            holds.put(key,amount);
        }finally {
            lock.unlock();
        }
        transactionService.record( null,userId,auctionId,amount,"HOLD");
    }

    @Override
    public void refundDeposit(String userId, String auctionId, double amount) {
        requireUser(userId);
        requireAuction(auctionId);
        String key= holdKey(userId,auctionId);
        double refunded;
        lock.lock();
        try{
            Double held=holds.get(key);
            if(held==null){
                throw new IllegalStateException("Không có cọc để hoàn");
            }
            holds.remove(key);
            addBalance(userId,held);
            refunded=held;
        }finally {
            lock.unlock();
        }
        transactionService.record( null,userId,auctionId,refunded,"REFUND");
    }

    @Override
    public void settlePayment(String winnerId, String sellerId, String auctionId, double finalPrice, double depositHeld) {
        requireUser(winnerId);
        requireUser(sellerId);
        requireAuction(auctionId);
        requirePositive(finalPrice);
        if(depositHeld<0){
            throw new IllegalArgumentException("depositHeld không hợp lệ");
        }
        String key= holdKey(winnerId,auctionId);
        double held;
        double refundExtra=0;
        double remainPay=0;
        lock.lock();
        try{
            held=holds.getOrDefault(key,depositHeld);
            if(held>finalPrice){
                refundExtra=held-finalPrice;
                addBalance(winnerId,refundExtra);//hoàn dư cọc
            }else if(held<finalPrice){
                remainPay=finalPrice-held;
                subtractBalance(winnerId,remainPay);// trừ phần còn lại
            }
            holds.remove(key);
            addBalance(sellerId,finalPrice);
        }finally {
            lock.unlock();
        }
        if(refundExtra>0){
            transactionService.record( null,winnerId,auctionId,refundExtra,"REFUND");
        }
        if(remainPay>0){
            transactionService.record( null,winnerId,auctionId,remainPay,"PAYMENT");
        }
        transactionService.record( null,sellerId,auctionId,finalPrice,"PAYMENT");
    }
    @Override
    public boolean hasHold(String userId, String auctionId) {
        if (userId == null || auctionId == null) {
            return false;
        }
        lock.lock();
        try {
            return holds.containsKey(holdKey(userId, auctionId));
        } finally {
            lock.unlock();
        }
    }
    @Override
    public double totalHeldDeposits() {
        lock.lock();
        try {
            double sum = 0;
            for (double v : holds.values()) {
                sum += v;
            }
            return sum;
        } finally {
            lock.unlock();
        }
    }
    private void addBalance(String userId,double amount){
        User user= userRepository.findById(userId)
                .orElseThrow(()-> new IllegalArgumentException("Không tìm thấy user: " + userId));
        Wallet w=user.getWallet();
        if(w==null){
            w=new Wallet("W_"+userId,0.0);
            user.setWallet(w);
        }
        w.setBalance(w.getBalance()+amount);
        userRepository.save(user);
    }
    private void subtractBalance(String userId, double amount) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy user: " + userId));
        Wallet w = user.getWallet();
        if (w == null) {
            w = new Wallet("W_" + userId, 0.0);
            user.setWallet(w);
        }
        if (w.getBalance() < amount) {
            throw new IllegalStateException("Số dư không đủ");
        }
        w.setBalance(w.getBalance() - amount);
        userRepository.save(user);
    }
    private String holdKey(String userId,String auctionId){
        return userId + "|" + auctionId;
    }
    private void requireAuction(String auctionId){
        if (auctionId == null || auctionId.isBlank()) {
            throw new IllegalArgumentException("auctionId không hợp lệ");
        }
    }
    private void requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId không hợp lệ");
        }
        if(userRepository.findById(userId).isEmpty()){
            throw new IllegalArgumentException("Không tìm thấy user: " + userId);
        }
    }
    private void requirePositive(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount phải lớn hơn 0");
        }
    }
}