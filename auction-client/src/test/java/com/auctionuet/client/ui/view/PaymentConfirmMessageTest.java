package com.auctionuet.client.ui.view;

import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentConfirmMessageTest {

    @ParameterizedTest
    @CsvSource({
            "10000000, 1000000, 9000000",
            "500, 500, 0",
            "100, 500, 0"
    })
    void remaining_isPriceMinusDepositFlooredAtZero(double price, double deposit, double expected) {
        AuctionDTO auction = new AuctionDTO();
        auction.setCurrentPrice(price);
        auction.setDepositAmount(deposit);

        assertEquals(expected, PaymentConfirmMessage.remaining(auction));
    }
}
