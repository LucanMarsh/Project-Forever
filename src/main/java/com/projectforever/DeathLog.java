package com.projectforever;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Remembers each player's death count, saved with the world. The number itself comes from the game's own statistic,
 * which is only available while a player is online, so the last known value is kept here.
 */
public class DeathLog extends SavedData {
	private static final Codec<DeathLog> CODEC = DeathCounts.Entry.CODEC.listOf()
		.fieldOf("players").codec()
		.xmap(DeathLog::new, log -> log.counts().players());
	// Fabric API allows a null data fixer for modded saved data.
	public static final SavedDataType<DeathLog> TYPE = new SavedDataType<>(
		ProjectForever.id("deaths"), () -> new DeathLog(List.of()), CODEC, null
	);

	private final Map<UUID, DeathCounts.Entry> entries = new LinkedHashMap<>();

	private DeathLog(List<DeathCounts.Entry> players) {
		players.forEach(entry -> this.entries.put(entry.id(), entry));
	}

	public static DeathLog of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Records new deaths and tells everyone when a count changes. */
	public void tick(MinecraftServer server) {
		List<ServerPlayer> online = server.getPlayerList().getPlayers();
		boolean changed = false;
		for (ServerPlayer player : online) {
			changed |= this.record(player);
		}

		if (changed) {
			online.forEach(this::send);
		}
	}

	public void send(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, DeathCounts.TYPE)) {
			ServerPlayNetworking.send(player, this.counts());
		}
	}

	public DeathCounts counts() {
		return new DeathCounts(List.copyOf(this.entries.values()));
	}

	private boolean record(ServerPlayer player) {
		DeathCounts.Entry entry = new DeathCounts.Entry(
			player.getUUID(), player.getGameProfile().name(), player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)));
		if (entry.equals(this.entries.put(entry.id(), entry))) {
			return false;
		}

		this.setDirty();
		return true;
	}
}
