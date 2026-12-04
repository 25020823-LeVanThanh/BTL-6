package com.auctionuet.server.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AutoBidConfig {
    private String auctionId;
    private String userId;
    private double maxBid;
    private double increment;
}