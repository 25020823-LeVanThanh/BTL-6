package com.auctionuet.server.network.server;

import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ConnectionHubPushToUserTest {

	@Test
	void pushToUserSendsOnlyMatchingClients() {
		ConnectionHub hub = new ConnectionHub();
		ClientHandler target = mock(ClientHandler.class);
		ClientHandler other = mock(ClientHandler.class);
		hub.bindUser(target, "u1");
		hub.bindUser(other, "u2");

		hub.pushToUser("u1", "{\"type\":\"PUSH\"}");

		verify(target).send("{\"type\":\"PUSH\"}");
		verify(other, never()).send(anyString());
	}

	@Test
	void unbindStopsFurtherPush() {
		ConnectionHub hub = new ConnectionHub();
		ClientHandler client = mock(ClientHandler.class);
		hub.bindUser(client, "u1");
		hub.unbind(client);
		hub.pushToUser("u1", "x");
		verify(client, never()).send(anyString());
	}

	@Test
	void disconnectedClearsBinding() {
		ConnectionHub hub = new ConnectionHub();
		ClientHandler client = mock(ClientHandler.class);
		hub.connected(client);
		hub.bindUser(client, "u1");
		hub.disconnected(client);
		hub.pushToUser("u1", "x");
		verify(client, never()).send(anyString());
	}
}
