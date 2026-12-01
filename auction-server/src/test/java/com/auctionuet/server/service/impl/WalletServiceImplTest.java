package com.auctionuet.server.service.impl;
import com.auctionuet.server.model.User;
import com.auctionuet.server.model.Wallet;
import com.auctionuet.server.repository.UserRepository;
import com.auctionuet.server.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WalletServiceImplTest {
    @Mock UserRepository userRepository;
    @Mock TransactionService transactionService;
    WalletServiceImpl wallet;
    User user;
    @BeforeEach
    void setUp() {
        wallet = new WalletServiceImpl(transactionService, userRepository);
        user = userWithBalance("u1", 1000.0);
        stubUser(user);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }
    @Test
    void deposit_increasesBalance_andRecordsDeposit() {
        wallet.deposit("u1", 500.0);
        assertEquals(1500.0, wallet.getBalance("u1"));
        verify(transactionService).record(isNull(), eq("u1"), isNull(), eq(500.0), eq("DEPOSIT"));
        verify(userRepository, atLeastOnce()).save(user);
    }
    @ParameterizedTest
    @CsvSource({ "0", "-1", "-100" })
    void deposit_rejectsNonPositive(double amount) {
        assertThrows(IllegalArgumentException.class, () -> wallet.deposit("u1", amount));
        verify(transactionService, never()).record(any(), any(), any(), anyDouble(), any());
    }
    @Test
    void deposit_rejectsUnknownUser() {
        when(userRepository.findById("ghost")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> wallet.deposit("ghost", 100));
    }
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "  " })
    void deposit_rejectsBlankUserId(String userId) {
        assertThrows(IllegalArgumentException.class, () -> wallet.deposit(userId, 100));
    }
    @Test
    void withdraw_decreasesBalance_andRecordsWithdraw() {
        wallet.withdraw("u1", 300.0);
        assertEquals(700.0, wallet.getBalance("u1"));
        verify(transactionService).record(isNull(), eq("u1"), isNull(), eq(300.0), eq("WITHDRAW"));
    }
    @Test
    void withdraw_whenInsufficient_throws() {
        assertThrows(IllegalStateException.class, () -> wallet.withdraw("u1", 2000.0));
        verify(transactionService, never()).record(any(), any(), any(), anyDouble(), any());
    }
    @Test
    void holdDeposit_subtractsBalance_oncePerAuction() {
        wallet.holdDeposit("u1", "a1", 200.0);
        assertEquals(800.0, wallet.getBalance("u1"));
        verify(transactionService).record(isNull(), eq("u1"), eq("a1"), eq(200.0), eq("HOLD"));
        assertThrows(IllegalStateException.class, () -> wallet.holdDeposit("u1", "a1", 200.0));
    }
    @Test
    void hold_whenInsufficientBalance_throws() {
        user.getWallet().setBalance(50);
        assertThrows(IllegalStateException.class, () -> wallet.holdDeposit("u1", "a1", 200));
    }
    @Test
    void refundDeposit_restoresHeldAmount() {
        wallet.holdDeposit("u1", "a1", 200.0);
        wallet.refundDeposit("u1", "a1", 0);
        assertEquals(1000.0, wallet.getBalance("u1"));
        verify(transactionService).record(isNull(), eq("u1"), eq("a1"), eq(200.0), eq("REFUND"));
    }
    @Test
    void refund_withoutHold_throws() {
        assertThrows(IllegalStateException.class, () -> wallet.refundDeposit("u1", "a1", 100));
    }
    @Test
    void settlePayment_paysRemaining_andCreditsSeller() {
        User seller = userWithBalance("seller", 0);
        stubUser(seller);
        wallet.holdDeposit("u1", "a1", 200.0);
        wallet.settlePayment("u1", "seller", "a1", 500.0, 200.0);
        assertEquals(500.0, wallet.getBalance("u1"));   // 1000-200-300
        assertEquals(500.0, wallet.getBalance("seller"));
        verify(transactionService).record(isNull(), eq("u1"), eq("a1"), eq(300.0), eq("PAYMENT"));
        verify(transactionService).record(isNull(), eq("seller"), eq("a1"), eq(500.0), eq("PAYMENT"));
    }
    private void stubUser(User u) {
        when(userRepository.findById(u.getId())).thenReturn(Optional.of(u));
    }
    private static User userWithBalance(String id, double balance) {
        User u = new User();
        u.setId(id);
        u.setWallet(new Wallet("W_" + id, balance));
        return u;
    }
}
