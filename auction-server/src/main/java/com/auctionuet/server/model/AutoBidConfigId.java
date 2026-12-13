package com.auctionuet.server.model;

import java.io.Serializable;
import java.util.Objects;

public class AutoBidConfigId implements Serializable {
    private String auctionId;
    private String userId;

    public AutoBidConfigId() {
    }

    public AutoBidConfigId(String auctionId, String userId) {
        this.auctionId = auctionId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof AutoBidConfigId that)) {
            return false;
        }
        return Objects.equals(auctionId, that.auctionId) && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(auctionId, userId);
    }
}
