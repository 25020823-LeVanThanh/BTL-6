package com.auctionuet.server.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "user_type")
@DiscriminatorValue("USER")
public class User implements Serializable {
    @Id
    @Column(nullable = false, length = 64)
    protected String id;

    protected String fullName;
    protected String email;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    protected Role role;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "account_username", unique = true)
    protected Account account;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "wallet_id", unique = true)
    protected Wallet wallet;

    public User() {}

    public User(String id, String fullName, String email, Role role, Account account) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.account = account;
        this.wallet = new Wallet("W_" + id, 0.0);
    }

    public String getId() {
        return id;
    }
    public void setId(String id) {
        this.id = id;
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

    public Role getRole() {
        return role;
    }
    public void setRole(Role role) {
        this.role = role;
    }

    public Account getAccount() {
        return account;
    }
    public void setAccount(Account account) {
        this.account = account;
    }

    public Wallet getWallet() {
        return wallet;
    }
    public void setWallet(Wallet wallet) {
        this.wallet = wallet;
    }

}
