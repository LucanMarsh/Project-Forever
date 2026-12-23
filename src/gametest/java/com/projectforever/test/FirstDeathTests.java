package com.projectforever.test;

import com.mojang.serialization.JsonOps;
import com.projectforever.DayTracker;
import com.projectforever.FirstDeaths;
import com.projectforever.ProjectForever;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FirstDeathTests {
	private static final String CREEPER = "first_death_creeper";
	private static final String BABY_ZOMBIE = "first_death_baby_zombie";

	@GameTest
	public void creeperKillingLucanFirstGivesLeifAStew(GameTestHelper helper) {
		withBoth(helper, (lucan, leif) -> {
			blowUp(helper, lucan);
			check(helper, lucan, CREEPER, true, 0);
			check(helper, leif, CREEPER, true, 1);
			ItemStack stew = leif.getInventory().getNonEquipmentItems().stream().filter(item -> item.is(Items.SUSPICIOUS_STEW)).findFirst().orElseThrow();
			helper.assertFalse(stew.get(DataComponents.SUSPICIOUS_STEW_EFFECTS).effects().isEmpty(), "the stew has no effect");
			tick(leif);
			check(helper, leif, CREEPER, true, 1);
		});
	}

	@GameTest
	public void babyZombieKillingLeifFirstGivesLucanAStew(GameTestHelper helper) {
		withBoth(helper, (lucan, leif) -> {
			biteToDeath(helper, leif, true);
			check(helper, leif, BABY_ZOMBIE, true, 0);
			check(helper, lucan, BABY_ZOMBIE, true, 1);
		});
	}

	@GameTest
	public void otherFirstDeathsGiveNothing(GameTestHelper helper) {
		withBoth(helper, (lucan, leif) -> {
			biteToDeath(helper, leif, false);
			biteToDeath(helper, lucan, true);
			checkNothing(helper, lucan, leif);
		});
		withBoth(helper, (lucan, leif) -> {
			blowUp(helper, leif);
			checkNothing(helper, lucan, leif);
		});
	}

	@GameTest
	public void anotherFirstDeathRulesOutTheAchievementForGood(GameTestHelper helper) {
		withBoth(helper, (lucan, leif) -> {
			lucan.kill(lucan.level());
			leif.kill(leif.level());
			for (int laterDeath = 0; laterDeath < 2; laterDeath++) {
				lucan = TestPlayers.respawn(lucan);
				leif = TestPlayers.respawn(leif);
				blowUp(helper, lucan);
				biteToDeath(helper, leif, true);
				checkNothing(helper, lucan, leif);
			}
		});
	}

	@GameTest
	public void eachPlayerHasTheirOwnFirstDeath(GameTestHelper helper) {
		withBoth(helper, (lucan, leif) -> {
			leif.kill(leif.level());
			leif = TestPlayers.respawn(leif);
			blowUp(helper, lucan);
			check(helper, lucan, CREEPER, true, 0);
			check(helper, leif, CREEPER, true, 1);
		});
	}

	@GameTest
	public void stewWaitsUntilTheSurvivorJoins(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer lucan = TestPlayers.join(server, TestSettings.LUCAN);
		try {
			blowUp(helper, lucan);
			var saved = FirstDeaths.TYPE.codec().encodeStart(JsonOps.INSTANCE, FirstDeaths.of(server)).getOrThrow();
			helper.assertTrue(saved.toString().contains("CREEPER"), "the stew owed was not saved: " + saved);
			FirstDeaths.TYPE.codec().parse(JsonOps.INSTANCE, saved).getOrThrow();
		} finally {
			ServerPlayer leif = TestPlayers.join(server, TestSettings.LEIF);
			tick(leif);
			check(helper, leif, CREEPER, true, 1);
			server.getPlayerList().remove(leif);
			server.getPlayerList().remove(lucan);
		}

		helper.succeed();
	}

	private static void withBoth(GameTestHelper helper, BiConsumer<ServerPlayer, ServerPlayer> test) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer lucan = TestPlayers.join(server, TestSettings.LUCAN);
		ServerPlayer leif = TestPlayers.join(server, TestSettings.LEIF);
		try {
			test.accept(lucan, leif);
		} finally {
			// Respawning replaces the player object, so ask the connection for the current one.
			server.getPlayerList().remove(lucan.connection.player);
			server.getPlayerList().remove(leif.connection.player);
		}

		helper.succeed();
	}

	private static void blowUp(GameTestHelper helper, ServerPlayer player) {
		moveIntoTheOpen(helper, player);
		Creeper creeper = EntityTypes.CREEPER.create(player.level(), EntitySpawnReason.COMMAND);
		creeper.snapTo(player.getX() + 1, player.getY(), player.getZ());
		player.setHealth(1);
		player.level().explode(creeper, creeper.getX(), creeper.getY(), creeper.getZ(), 3, Level.ExplosionInteraction.NONE);
		requireDead(player);
	}

	private static void biteToDeath(GameTestHelper helper, ServerPlayer player, boolean baby) {
		moveIntoTheOpen(helper, player);
		Zombie zombie = EntityTypes.ZOMBIE.create(player.level(), EntitySpawnReason.COMMAND);
		zombie.snapTo(player.getX() + 1, player.getY(), player.getZ());
		zombie.setBaby(baby);
		player.setHealth(1);
		zombie.doHurtTarget(player.level(), player);
		requireDead(player);
	}

	/**
	 * High above this test, no block shields the player and a blast cannot reach the other player on the ground.
	 * Away from the test the chunk may not be loaded yet, and explosions miss players there.
	 */
	private static void moveIntoTheOpen(GameTestHelper helper, ServerPlayer player) {
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 100, 0.5)));
	}

	private static void requireDead(ServerPlayer player) {
		if (player.isAlive()) {
			throw new IllegalStateException(player.getPlainTextName() + " survived, so the test proves nothing");
		}

		tick(player);
	}

	private static void tick(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		FirstDeaths.of(server).tick(server, DayTracker.current().config());
	}

	private static void checkNothing(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			check(helper, player, CREEPER, false, 0);
			check(helper, player, BABY_ZOMBIE, false, 0);
		}
	}

	private static void check(GameTestHelper helper, ServerPlayer player, String advancement, boolean achieved, int stews) {
		var holder = player.level().getServer().getAdvancements().get(ProjectForever.id(advancement));
		String name = player.getPlainTextName();
		helper.assertValueEqual(player.getAdvancements().getOrStartProgress(holder).isDone(), achieved, name + " has " + advancement);
		helper.assertValueEqual(player.getInventory().countItem(Items.SUSPICIOUS_STEW), stews, "stews held by " + name);
	}
}
