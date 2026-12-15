package com.auctionuet.server.network.handler;

import com.auctionuet.protocol.Request;
import com.auctionuet.protocol.Response;
import com.auctionuet.protocol.dto.request.item.ItemIdRequestDTO;
import com.auctionuet.protocol.dto.request.item.RestockItemRequestDTO;
import com.auctionuet.protocol.dto.response.item.StockHistoryDTO;
import com.auctionuet.protocol.enums.StockChangeType;
import com.auctionuet.server.mapper.ItemMapper;
import com.auctionuet.server.model.Product;
import com.auctionuet.server.model.StockHistory;
import com.auctionuet.server.model.User;
import com.auctionuet.server.service.PermissionService;
import com.auctionuet.server.service.ProductService;
import com.auctionuet.server.service.SessionService;
import com.auctionuet.server.service.StockService;
import org.springframework.stereotype.Component;

import java.util.List;

/** RESTOCK_ITEM = chỉ thêm; WITHDRAW_ITEM = chỉ rút. */
@Component
public class StockHandler {
    private final SessionService sessions;
    private final PermissionService permissions;
    private final ProductService products;
    private final StockService stock;

    public StockHandler(SessionService sessions, PermissionService permissions,
                        ProductService products, StockService stock) {
        this.sessions = sessions;
        this.permissions = permissions;
        this.products = products;
        this.stock = stock;
    }

    public Response restock(Request request) {
        return apply(request, true);
    }

    public Response withdraw(Request request) {
        return apply(request, false);
    }

    public Response history(Request request) {
        User user = authenticate(request);
        ItemIdRequestDTO dto = request.getDataAs(ItemIdRequestDTO.class);
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();
        requireViewer(products.getProductById(dto.getItemId()), user);
        return Response.ok(toDtos(stock.history(dto.getItemId())));
    }

    private Response apply(Request request, boolean add) {
        User user = authenticate(request);
        RestockItemRequestDTO dto = request.getDataAs(RestockItemRequestDTO.class);
        if (dto == null) {
            throw new IllegalArgumentException("Invalid DTO");
        }
        dto.validate();
        Product updated = add
                ? stock.restock(dto.getItemId(), user.getId(), dto.getQuantity())
                : stock.withdraw(dto.getItemId(), user.getId(), dto.getQuantity());
        return Response.ok(ItemMapper.toDto(updated));
    }

    private User authenticate(Request request) {
        if (request == null || request.getToken() == null || request.getToken().isBlank()) {
            throw new SecurityException("Invalid token");
        }
        return sessions.getUserByToken(request.getToken())
                .orElseThrow(() -> new SecurityException("Invalid token"));
    }

    private void requireViewer(Product product, User user) {
        boolean owner = product.getSeller() != null && user.getId().equals(product.getSeller().getId());
        if (!owner && !permissions.isAdmin(user)) {
            throw new SecurityException("Current user does not have permission to view stock history");
        }
    }

    private List<StockHistoryDTO> toDtos(List<StockHistory> histories) {
        return histories.stream().map(this::toDto).toList();
    }

    private StockHistoryDTO toDto(StockHistory h) {
        StockChangeType type = "OUT".equalsIgnoreCase(h.resolvedChangeType())
                ? StockChangeType.OUT
                : StockChangeType.IN;
        return new StockHistoryDTO(h.getId(), h.getProductId(), h.getQuantity(), type, h.getCreatedAt());
    }
}
