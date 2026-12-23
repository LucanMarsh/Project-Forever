package com.projectforever.test;

import com.mojang.serialization.JsonOps;
import com.projectforever.DeathCounts;
import com.projectforever.DeathLog;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class DeathTests {
	@GameTest
	public void deathsAreCountedPerPlayerAndKeptAfterLeaving(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		DeathLog log = DeathLog.of(server);
		UUID[] ids = new UUID[2];
		TestPlayers.with(server, 2, 0, players -> {
			ids[0] = players.get(0).getUUID();
			ids[1] = players.get(1).getUUID();
			log.tick(server);
			helper.assertValueEqual(deaths(log, ids[0]), 0, "deaths before dying");

			ServerPlayer unlucky = players.get(0);
			unlucky.kill(unlucky.level());
			log.tick(server);
			log.tick(server);
			helper.assertValueEqual(deaths(log, ids[0]), 1, "deaths after dying once");
			helper.assertValueEqual(deaths(log, ids[1]), 0, "deaths of the other player");
		});

		log.tick(server);
		helper.assertValueEqual(deaths(log, ids[0]), 1, "deaths after leaving");
		helper.succeed();
	}

	@GameTest
	public void deathsSurviveSavingAndLoading(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		TestPlayers.with(server, 1, 0, players -> {
			players.getFirst().kill(players.getFirst().level());
			DeathLog log = DeathLog.of(server);
			log.tick(server);
			var saved = DeathLog.TYPE.codec().encodeStart(JsonOps.INSTANCE, log).getOrThrow();
			DeathLog loaded = DeathLog.TYPE.codec().parse(JsonOps.INSTANCE, saved).getOrThrow();
			helper.assertValueEqual(loaded.counts(), log.counts(), "death counts after loading");
			helper.assertValueEqual(deaths(loaded, players.getFirst().getUUID()), 1, "deaths after loading");
		});
		helper.succeed();
	}

	private static int deaths(DeathLog log, UUID player) {
		return log.counts().players().stream()
			.filter(entry -> entry.id().equals(player))
			.mapToInt(DeathCounts.Entry::deaths)
			.findFirst()
			.orElse(-1);
	}
}
