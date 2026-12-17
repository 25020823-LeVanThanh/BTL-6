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
        AdminUserDTO user = new AdminUserDTO("U1", "seller01", UserRole.SELLER, AccountStatus.BLOCKED, 4);

        Response ok = Response.ok(List.of(user));
        Response restored = gson.fromJson(ok.toJson(), Response.class);
        assertEquals("RESPONSE", restored.getType());
        assertEquals("OK", restored.getStatus());
        AdminUserDTO restoredUser = restored.getDataListAs(AdminUserDTO.class).get(0);
        assertEquals("seller01", restoredUser.getUsername());
        assertEquals(4, restoredUser.getReputationStars());

        Response error = Response.error("Token không hợp lệ hoặc đã hết hạn");
        assertEquals("ERROR", gson.fromJson(error.toJson(), Response.class).getStatus());
        assertEquals("UNAUTHORIZED", Response.unauthorized("Sai mật khẩu").getStatus());
    }

    @Test
    void localDateTimeIsAnIsoStringAndPushIsMarked() {
        SystemMonitorDTO snapshot = new SystemMonitorDTO(
                2, 1, 4, LocalDateTime.of(2026, 11, 30, 18, 5, 9));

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

        PushMessage blocked = new PushMessage(
                PushActionType.ACCOUNT_BLOCKED,
                new com.auctionuet.protocol.dto.push.PushEvents.AccountBlockedPush("u1", "locked"));
        PushMessage blockedRestored = gson.fromJson(blocked.toJson(), PushMessage.class);
        assertEquals(PushActionType.ACCOUNT_BLOCKED, blockedRestored.getPushType());
        assertEquals("locked",
                blockedRestored.getDataAs(com.auctionuet.protocol.dto.push.PushEvents.AccountBlockedPush.class)
                        .getMessage());
    }
}
