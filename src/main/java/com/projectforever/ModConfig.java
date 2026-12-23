package com.projectforever;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Server settings, stored in {@code config/projectforever.json}.
 *
 * @param playersRequired how many players must be online for time to count
 * @param unlockDays      the day together on which each armour unlocks, keyed by {@link Stage#id}
 * @param maxFireworks    most firework rockets a player may carry
 * @param lucan           Lucan's Minecraft name, for {@link FirstDeaths}; blank turns those rules off
 * @param leif            Leif's Minecraft name, likewise
 */
public record ModConfig(int playersRequired, Map<String, Integer> unlockDays, int maxFireworks, String lucan, String leif) {
	private static final String DEFAULT_LUCAN = "Player0";
	private static final String DEFAULT_LEIF = "Player1";
	private static final ModConfig DEFAULT = new ModConfig(2, defaultUnlockDays(), 10, DEFAULT_LUCAN, DEFAULT_LEIF);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** Files written before the names were added do not have them, so those use the defaults. */
	public ModConfig {
		lucan = lucan == null ? DEFAULT_LUCAN : lucan;
		leif = leif == null ? DEFAULT_LEIF : leif;
	}

	/** Loads the settings, writing the defaults first if there is no file yet. A broken file stops startup. */
	public static ModConfig load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(ProjectForever.MOD_ID + ".json");
		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, GSON.toJson(DEFAULT));
				return DEFAULT;
			}

			ModConfig config = GSON.fromJson(Files.readString(file), ModConfig.class);
			if (config == null || !config.isValid()) {
				throw new IllegalStateException(file + " needs playersRequired >= 1, maxFireworks >= 0 and an unlockDays entry for each of "
					+ defaultUnlockDays().keySet() + ", each later than the one before");
			}

			return config;
		} catch (IOException | JsonParseException e) {
			throw new IllegalStateException("Could not read " + file, e);
		}
	}

	/** Unlock days in stage order. */
	public List<Integer> unlockDaysInOrder() {
		return Arrays.stream(Stage.values()).map(stage -> this.unlockDays.get(stage.id)).toList();
	}

	private boolean isValid() {
		if (this.playersRequired < 1 || this.maxFireworks < 0 || this.unlockDays == null || this.unlockDays.size() != Stage.values().length) {
			return false;
		}

		int previous = 0;
		for (Stage stage : Stage.values()) {
			Integer day = this.unlockDays.get(stage.id);
			if (day == null || day <= previous) {
				return false;
			}

			previous = day;
		}

		return true;
	}

	private static Map<String, Integer> defaultUnlockDays() {
		Map<String, Integer> days = new LinkedHashMap<>();
		for (Stage stage : Stage.values()) {
			days.put(stage.id, stage.defaultUnlockDay);
		}

		return days;
	}
}
