package com.projectforever;

import com.mojang.serialization.Codec;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.util.Util;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * If Lucan's first death is a creeper, or Leif's first death is a baby zombie, both get an achievement and the
 * survivor gets a suspicious stew. If a player's first death is anything else, their achievement can never happen.
 * Stews still owed are saved with the world, in case the survivor is offline or dead.
 */
public class FirstDeaths extends SavedData {
	private static final Codec<FirstDeaths> CODEC = Codec.STRING.xmap(Fate::valueOf, Fate::name).listOf()
		.fieldOf("stews_owed").codec()
		.xmap(FirstDeaths::new, data -> List.copyOf(data.stewsOwed));
	// Fabric API allows a null data fixer for modded saved data.
	public static final SavedDataType<FirstDeaths> TYPE = new SavedDataType<>(
		ProjectForever.id("first_deaths"), () -> new FirstDeaths(List.of()), CODEC, null
	);

	private final Set<Fate> stewsOwed = EnumSet.noneOf(Fate.class);

	private FirstDeaths(List<Fate> stewsOwed) {
		this.stewsOwed.addAll(stewsOwed);
	}

	public static FirstDeaths of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Call after the game has added this death to the player's statistics. */
	public void onDeath(ServerPlayer player, DamageSource source, ModConfig config) {
		if (player.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)) != 1) {
			return;
		}

		for (Fate fate : Fate.values()) {
			if (isNamed(player, fate.victim(config)) && fate.matches(source)) {
				Achievements.set(player, ProjectForever.id(fate.advancement), true);
				this.stewsOwed.add(fate);
				this.setDirty();
			}
		}
	}

	/** Hands over any stew owed to a player who is online and alive. */
	public void tick(MinecraftServer server, ModConfig config) {
		for (Fate fate : List.copyOf(this.stewsOwed)) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (player.isAlive() && isNamed(player, fate.survivor(config))) {
					Achievements.set(player, ProjectForever.id(fate.advancement), true);
					player.getInventory().placeItemBackInInventory(randomStew(player), Prediction.SERVER_ONLY);
					this.stewsOwed.remove(fate);
					this.setDirty();
				}
			}
		}
	}

	private static boolean isNamed(ServerPlayer player, String name) {
		return player.getGameProfile().name().equalsIgnoreCase(name);
	}

	/** A stew with the effect of a random flower, so it may help or hurt. */
	private static ItemStack randomStew(ServerPlayer player) {
		ItemStack stew = new ItemStack(Items.SUSPICIOUS_STEW);
		SuspiciousEffectHolder flower = Util.getRandom(SuspiciousEffectHolder.getAllEffectHolders(), player.getRandom());
		stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, flower.getSuspiciousEffects());
		return stew;
	}

	private enum Fate {
		CREEPER("first_death_creeper") {
			@Override
			boolean matches(DamageSource source) {
				return source.getDirectEntity() instanceof Creeper;
			}

			@Override
			String victim(ModConfig config) {
				return config.lucan();
			}

			@Override
			String survivor(ModConfig config) {
				return config.leif();
			}
		},
		BABY_ZOMBIE("first_death_baby_zombie") {
			@Override
			boolean matches(DamageSource source) {
				return source.getEntity() instanceof Zombie zombie && zombie.isBaby();
			}

			@Override
			String victim(ModConfig config) {
				return config.leif();
			}

			@Override
			String survivor(ModConfig config) {
				return config.lucan();
			}
		};

		private final String advancement;

		Fate(String advancement) {
			this.advancement = advancement;
		}

		abstract boolean matches(DamageSource source);

		abstract String victim(ModConfig config);

		abstract String survivor(ModConfig config);
	}
}
