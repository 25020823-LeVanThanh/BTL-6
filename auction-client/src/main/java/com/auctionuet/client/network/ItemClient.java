package com.auctionuet.client.network;

import com.auctionuet.protocol.ActionType;
import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;
import com.auctionuet.protocol.dto.request.item.CreateItemRequestDTO;
import com.auctionuet.protocol.dto.request.item.ItemIdRequestDTO;
import com.auctionuet.protocol.dto.response.auction.AuctionDTO;
import com.auctionuet.protocol.dto.response.item.ItemDTO;
import com.auctionuet.protocol.dto.response.item.StockHistoryDTO;
import com.auctionuet.protocol.enums.StockChangeType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemClient {

    public ItemDTO createItem(String token, CreateItemRequestDTO data) throws Exception {
        Response response = ServerConnection.getInstance()
                .sendRequest(Request.fromDto(ActionType.CREATE_ITEM, data, token));
        if ("OK".equals(response.getStatus())) {
            return response.getDataAs(ItemDTO.class);
        }
        throw new Exception(response.getMessage());
    }

    public List<ItemDTO> getMyItems(String token) throws Exception {
        Response response = ServerConnection.getInstance()
                .sendRequest(new Request(ActionType.GET_MY_ITEMS, null, token));
        if ("OK".equals(response.getStatus())) {
            return response.getDataListAs(ItemDTO.class);
        }
        throw new Exception(response.getMessage());
    }

    public void deleteItem(String token, String itemId) throws Exception {
        ItemIdRequestDTO data = new ItemIdRequestDTO();
        data.setItemId(itemId);
        Response response = ServerConnection.getInstance()
                .sendRequest(Request.fromDto(ActionType.DELETE_ITEM, data, token));
        if (!"OK".equals(response.getStatus())) {
            throw new Exception(response.getMessage());
        }
    }

    public List<AuctionDTO> getItemAuctionHistory(String token, String itemId) throws Exception {
        ItemIdRequestDTO data = new ItemIdRequestDTO();
        data.setItemId(itemId);

        Response response = ServerConnection.getInstance()
                .sendRequest(Request.fromDto(ActionType.GET_ITEM_AUCTION_HISTORY, data, token));

        if ("OK".equals(response.getStatus())) {
            return response.getDataListAs(AuctionDTO.class);
        }
        throw new Exception(response.getMessage());
    }

    public ItemDTO restockItem(String token, String itemId, int quantity) throws Exception {
        return adjustStock(token, itemId, quantity, ActionType.RESTOCK_ITEM, StockChangeType.IN);
    }

    /** Rút hàng dùng action riêng WITHDRAW_ITEM — luôn trừ tồn kho. */
    public ItemDTO withdrawItem(String token, String itemId, int quantity) throws Exception {
        return adjustStock(token, itemId, quantity, ActionType.WITHDRAW_ITEM, StockChangeType.OUT);
    }

    private ItemDTO adjustStock(String token, String itemId, int quantity,
                                ActionType action, StockChangeType type) throws Exception {
        Map<String, Object> data = new HashMap<>();
        data.put("itemId", itemId);
        data.put("quantity", quantity);
        data.put("changeType", type.name());

        Response response = ServerConnection.getInstance()
                .sendRequest(new Request(action, data, token));

        if ("OK".equals(response.getStatus())) {
            return response.getDataAs(ItemDTO.class);
        }
        throw new Exception(response.getMessage());
    }

    public List<StockHistoryDTO> getStockHistory(String token, String itemId) throws Exception {
        ItemIdRequestDTO data = new ItemIdRequestDTO();
        data.setItemId(itemId);

        Response response = ServerConnection.getInstance()
                .sendRequest(Request.fromDto(ActionType.GET_ITEM_STOCK_HISTORY, data, token));

        if ("OK".equals(response.getStatus())) {
            return response.getDataListAs(StockHistoryDTO.class);
        }
        throw new Exception(response.getMessage());
    }
}
