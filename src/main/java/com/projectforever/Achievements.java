package com.projectforever;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Grants the mod's own advancements, which the game never grants by itself. */
final class Achievements {
	private static final String CRITERION = "unlocked";

	private Achievements() {
	}

	/** Granting an advancement the player does not have yet shows the achievement popup. */
	static void set(ServerPlayer player, Identifier id, boolean unlocked) {
		AdvancementHolder advancement = player.level().getServer().getAdvancements().get(id);
		if (advancement == null) {
			ProjectForever.LOGGER.error("Advancement {} is missing from the mod's data", id);
		} else if (unlocked) {
			player.getAdvancements().award(advancement, CRITERION);
		} else {
			player.getAdvancements().revoke(advancement, CRITERION);
		}
	}
}
