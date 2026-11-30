package com.auctionuet.protocol;

import com.auctionuet.protocol.dto.request.admin.GetAllUsersRequestDTO;
import com.auctionuet.protocol.dto.response.admin.AdminUserDTO;
import com.auctionuet.protocol.dto.response.admin.SystemMonitorDTO;
import com.auctionuet.protocol.enums.AccountStatus;
import com.auctionuet.protocol.enums.UserRole;
import com.auctionuet.protocol.util.NetworkGson;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvelopeSmokeTest {
    private final Gson gson = NetworkGson.create();

    @Test
    void requestRoundTripKeepsActionTokenAndData() {
        GetAllUsersRequestDTO filter = new GetAllUsersRequestDTO();
        filter.setUsernameQuery("admin");
        filter.setRole(UserRole.ADMIN);
        filter.setStatus(AccountStatus.ACTIVE);

        Request request = Request.fromDto(ActionType.GET_ALL_USERS, filter, "token-1");
        Request restored = gson.fromJson(request.toJson(), Request.class);

        assertEquals(ActionType.GET_ALL_USERS, restored.getAction());
        assertEquals("token-1", restored.getToken());
        assertEquals("admin", restored.getDataAs(GetAllUsersRequestDTO.class).getUsernameQuery());
        assertEquals(UserRole.ADMIN, restored.getDataAs(GetAllUsersRequestDTO.class).getRole());
    }

    @Test
    void responseOkAndErrorUseTheSharedEnvelope() {
        AdminUserDTO user = new AdminUserDTO();
        user.setId("U1");
        user.setUsername("seller01");
        user.setRole(UserRole.SELLER);
        user.setStatus(AccountStatus.BLOCKED);

        Response ok = Response.ok(List.of(user));
        Response restored = gson.fromJson(ok.toJson(), Response.class);
        assertEquals("RESPONSE", restored.getType());
        assertEquals("OK", restored.getStatus());
        assertEquals("seller01", restored.getDataListAs(AdminUserDTO.class).get(0).getUsername());

        Response error = Response.error("Token không hợp lệ hoặc đã hết hạn");
        assertEquals("ERROR", gson.fromJson(error.toJson(), Response.class).getStatus());
        assertEquals("UNAUTHORIZED", Response.unauthorized("Sai mật khẩu").getStatus());
    }

    @Test
    void localDateTimeIsAnIsoStringAndPushIsMarked() {
        SystemMonitorDTO snapshot = new SystemMonitorDTO();
        snapshot.setActiveConnectionCount(2);
        snapshot.setLiveAuctionCount(1);
        snapshot.setSequence(4);
        snapshot.setCapturedAt(LocalDateTime.of(2026, 11, 30, 18, 5, 9));

        String json = Response.ok(snapshot).toJson();
        assertTrue(json.contains("2026-11-30T18:05:09"));
        assertFalse(json.contains("\"year\""));

        SystemMonitorDTO restored = gson.fromJson(json, Response.class).getDataAs(SystemMonitorDTO.class);
        assertEquals(LocalDateTime.of(2026, 11, 30, 18, 5, 9), restored.getCapturedAt());
        assertEquals(2, restored.getActiveConnectionCount());

        PushMessage push = new PushMessage(PushActionType.SYSTEM_MONITOR_UPDATED, snapshot);
        assertEquals("PUSH", push.getType());
        assertEquals(PushActionType.SYSTEM_MONITOR_UPDATED, gson.fromJson(push.toJson(), PushMessage.class).getPushType());
        assertNull(MessageSerializer.deserialize("{"));
        assertEquals("OK", gson.fromJson(MessageSerializer.serialize(Response.ok("pong")), Response.class).getStatus());
    }
}
