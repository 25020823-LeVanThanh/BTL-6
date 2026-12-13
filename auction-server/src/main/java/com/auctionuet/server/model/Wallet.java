package com.auctionuet.server.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.io.Serializable;

@Entity
@Table(name = "wallets")
public class Wallet implements Serializable{
    @Id
    @Column(nullable = false, length = 64)
    private String walletId;

    @Column(nullable = false)
    private double balance;

    public Wallet() {
        this.balance = 0.0;
    }

    public Wallet(String walletId, double balance) {
        this.walletId = walletId;
        this.balance = balance;
    }

    public String getWalletId() {
        return walletId;
    }
    public void setWalletId(String walletId) {
        this.walletId = walletId;
    }

    public double getBalance() {
        return balance;
    }
    public void setBalance(double balance) {
        this.balance = balance;
    }
}
