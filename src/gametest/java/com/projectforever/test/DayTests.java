package com.projectforever.test;

import com.projectforever.DayTracker;
import com.projectforever.Milestones;
import com.projectforever.Stage;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;

public class DayTests {
	@GameTest
	public void eachStageUnlocksOnItsDay(GameTestHelper helper) {
		TestPlayers.with(helper.getLevel().getServer(), 2, 0, players -> {
			int[][] daysAndStages = {{0, 0}, {19, 0}, {20, 1}, {29, 1}, {30, 2}, {44, 2}, {45, 3}, {69, 3}, {70, 4}, {109, 4}, {110, 5}, {179, 5}, {180, 6}, {294, 6}, {295, 7}, {1000, 7}};
			for (int[] expected : daysAndStages) {
				TestPlayers.setDays(expected[0]);
				helper.assertValueEqual(DayTracker.currentMilestones().stagesUnlocked(), expected[1], "stages at day " + expected[0]);
			}

			TestPlayers.setDays(110);
			helper.assertValueEqual(DayTracker.currentMilestones().daysUntil(Stage.DIAMOND), 70L, "days until diamond");
			TestPlayers.setDays(237);
			helper.assertValueEqual(DayTracker.currentMilestones().daysUntil(Stage.NETHERITE), 58L, "days until netherite");
			helper.assertValueEqual(DayTracker.currentMilestones().ticksIntoStage(Stage.NETHERITE), 57L * Milestones.TICKS_PER_DAY, "ticks into netherite");
			helper.assertValueEqual(DayTracker.currentMilestones().stageTicks(Stage.NETHERITE), 115L * Milestones.TICKS_PER_DAY, "length of netherite");
		});
		helper.succeed();
	}

	@GameTest
	public void timeOnlyCountsWithBothPlayersOnline(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		TestPlayers.with(server, 1, 5, players -> {
			helper.assertValueEqual(ticksCountedFor(server, 1000), 0L, "ticks with one player");
			ServerPlayer friend = TestPlayers.join(server, "friend");
			players.add(friend);
			DayTracker.current().tick();
			helper.assertValueEqual(ticksCountedFor(server, 1000), 1000L, "ticks with two players");
		});
		helper.succeed();
	}

	@GameTest
	public void sleepingCountsButClockCommandsDoNot(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		TestPlayers.with(server, 2, 5, players -> {
			helper.assertValueEqual(ticksCountedFor(server, 11000), 11000L, "ticks for a slept night");
			helper.assertValueEqual(ticksCountedFor(server, 24000 * 50), 0L, "ticks for a 50 day jump");
			helper.assertValueEqual(ticksCountedFor(server, -5000), 0L, "ticks for a jump back");
		});
		helper.succeed();
	}

	@GameTest
	public void unlockGrantsTheAdvancement(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		TestPlayers.with(server, 2, 0, players -> {
			var leather = server.getAdvancements().get(Stage.LEATHER.advancement());
			var copper = server.getAdvancements().get(Stage.COPPER.advancement());
			for (int days : new int[] {19, 20}) {
				TestPlayers.setDays(days);
				for (ServerPlayer player : players) {
					helper.assertValueEqual(player.getAdvancements().getOrStartProgress(leather).isDone(), days == 20, "leather advancement at day " + days);
					helper.assertFalse(player.getAdvancements().getOrStartProgress(copper).isDone(), "copper advancement came early");
				}
			}
		});
		helper.succeed();
	}

	private static long ticksCountedFor(MinecraftServer server, int clockTicks) {
		Holder<WorldClock> clock = server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
		Milestones before = DayTracker.currentMilestones();
		server.clockManager().setTotalTicks(clock, server.overworld().getOverworldClockTime() + clockTicks);
		DayTracker.current().tick();
		return DayTracker.currentMilestones().ticksTogether() - before.ticksTogether();
	}
}
