package com.auctionuet.server.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Entity
@Table(name = "auto_bid_configs")
@IdClass(AutoBidConfigId.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoBidConfig implements Serializable {
    @Id
    private String auctionId;

    @Id
    private String userId;
    private double maxBid;
    private double increment;
}