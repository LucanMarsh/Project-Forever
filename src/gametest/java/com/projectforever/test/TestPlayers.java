package com.projectforever.test;

import com.mojang.authlib.GameProfile;
import com.projectforever.DayTracker;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/** Puts pretend players on the server so rules can be tested without real clients. */
final class TestPlayers {
	private TestPlayers() {
	}

	static ServerPlayer join(MinecraftServer server, String name) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		// Players cannot be hurt until their client reports that it has loaded.
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}

	/** Brings a dead player back, as pressing Respawn does. The game makes a new player object. */
	static ServerPlayer respawn(ServerPlayer dead) {
		dead.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
		ServerPlayer player = dead.connection.player;
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}

	/** Runs a test with this many players online and the given days together, then removes them again. */
	static void with(MinecraftServer server, int count, int days, Consumer<List<ServerPlayer>> test) {
		List<ServerPlayer> players = new ArrayList<>();
		try {
			for (int i = 0; i < count; i++) {
				players.add(join(server, "tester" + i));
			}

			setDays(days);
			test.accept(players);
		} finally {
			players.forEach(server.getPlayerList()::remove);
			setDays(0);
		}
	}

	static void setDays(int days) {
		DayTracker.current().setDaysTogether(days);
		DayTracker.current().tick();
	}
}
