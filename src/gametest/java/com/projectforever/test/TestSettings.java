package com.projectforever.test;

import com.projectforever.ProjectForever;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Writes the settings for the test server. Leif's name is left out, as in files from before it was a setting. */
public class TestSettings implements ModInitializer {
	/** The name the game gives the real client in {@link ScreenTest}. */
	static final String LUCAN = "Player0";
	static final String LEIF = "Player1";

	@Override
	public void onInitialize() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(ProjectForever.MOD_ID + ".json");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, """
				{
				  "playersRequired": 2,
				  "unlockDays": {"leather": 20, "copper": 30, "gold": 45, "chainmail": 70, "iron": 110, "diamond": 180, "netherite": 295},
				  "maxFireworks": 10,
				  "lucan": "%s"
				}
				""".formatted(LUCAN));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
