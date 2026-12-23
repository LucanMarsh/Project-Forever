package com.projectforever;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Counts the Minecraft time that passes while enough players are online, and announces each unlock. */
public final class DayTracker {
	private static final Identifier ROOT_ADVANCEMENT = ProjectForever.id("root");
	private static final String CRITERION = "unlocked";
	private static final int SYNC_INTERVAL_TICKS = 20;
	private static volatile @Nullable DayTracker current;

	private final MinecraftServer server;
	private final ModConfig config;
	private final TogetherTime time;
	private long lastClock;
	private Milestones milestones;

	private DayTracker(MinecraftServer server, ModConfig config) {
		this.server = server;
		this.config = config;
		this.time = server.getDataStorage().computeIfAbsent(TogetherTime.TYPE);
		this.lastClock = server.overworld().getOverworldClockTime();
		this.milestones = this.snapshot();
	}

	public static void start(MinecraftServer server) {
		current = new DayTracker(server, ModConfig.load());
	}

	public static void stop() {
		current = null;
	}

	public static @Nullable DayTracker current() {
		return current;
	}

	public static @Nullable Milestones currentMilestones() {
		DayTracker tracker = current;
		return tracker == null ? null : tracker.milestones;
	}

	public void tick() {
		this.countTime();
		Milestones previous = this.milestones;
		this.milestones = this.snapshot();
		this.announceUnlocks();

		boolean changed = previous.playersOnline() != this.milestones.playersOnline()
			|| previous.stagesUnlocked() != this.milestones.stagesUnlocked();
		if (changed || this.server.getTickCount() % SYNC_INTERVAL_TICKS == 0) {
			this.server.getPlayerList().getPlayers().forEach(this::sync);
		}

		for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
			ArmorRules.removeLockedArmor(player);
			FireworkRules.removeExcess(player);
		}
	}

	public void onJoin(ServerPlayer player) {
		this.syncAdvancements(player);
		this.sync(player);
	}

	/** Replaces the total days played together. */
	public void setDaysTogether(int days) {
		this.time.setTicks(days * Milestones.TICKS_PER_DAY);
	}

	/**
	 * Adds however far the overworld clock moved this tick. Sleeping jumps the clock to morning, so the skipped night
	 * counts. Moves backwards or by more than a day only come from commands and are ignored.
	 */
	private void countTime() {
		long clock = this.server.overworld().getOverworldClockTime();
		long elapsed = clock - this.lastClock;
		this.lastClock = clock;
		if (this.milestones.isCounting() && elapsed > 0L && elapsed <= Milestones.TICKS_PER_DAY) {
			this.time.setTicks(this.time.ticks() + elapsed);
		}
	}

	private Milestones snapshot() {
		return new Milestones(
			this.time.ticks(),
			this.config.unlockDaysInOrder(),
			this.config.maxFireworks(),
			this.server.getPlayerList().getPlayerCount(),
			this.config.playersRequired()
		);
	}

	private void announceUnlocks() {
		int unlocked = this.milestones.stagesUnlocked();
		int announced = this.time.stagesAnnounced();
		if (unlocked == announced) {
			return;
		}

		this.time.setStagesAnnounced(unlocked);
		for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
			this.syncAdvancements(player);
			if (unlocked > announced) {
				showTitle(player, Stage.values()[unlocked - 1]);
			}
		}
	}

	/** Keep the text short: the game draws titles at four times normal size and does not wrap them. */
	private static void showTitle(ServerPlayer player, Stage stage) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 30));
		player.connection.send(new ClientboundSetSubtitleTextPacket(
			Component.literal(stage.title + " armour unlocked").withStyle(ChatFormatting.GRAY)));
		player.connection.send(new ClientboundSetTitleTextPacket(
			Component.literal(stage.title + " Age").withStyle(stage.color, ChatFormatting.BOLD)));
	}

	/** Makes the player's advancements match the unlocked stages. Granting one shows the achievement popup. */
	private void syncAdvancements(ServerPlayer player) {
		this.setAdvancement(player, ROOT_ADVANCEMENT, true);
		for (Stage stage : Stage.values()) {
			this.setAdvancement(player, stage.advancement(), this.milestones.isUnlocked(stage));
		}
	}

	private void setAdvancement(ServerPlayer player, Identifier id, boolean unlocked) {
		AdvancementHolder advancement = this.server.getAdvancements().get(id);
		if (advancement == null) {
			ProjectForever.LOGGER.error("Advancement {} is missing from the mod's data", id);
		} else if (unlocked) {
			player.getAdvancements().award(advancement, CRITERION);
		} else {
			player.getAdvancements().revoke(advancement, CRITERION);
		}
	}

	private void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, Milestones.TYPE)) {
			ServerPlayNetworking.send(player, this.milestones);
		}
	}
}
