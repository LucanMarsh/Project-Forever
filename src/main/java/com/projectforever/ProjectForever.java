package com.projectforever;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProjectForever implements ModInitializer {
	public static final String MOD_ID = "projectforever";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(Milestones.TYPE, Milestones.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DeathCounts.TYPE, DeathCounts.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(DayTracker::start);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> DayTracker.stop());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			DayTracker tracker = DayTracker.current();
			if (tracker != null) {
				tracker.tick();
			}

			DeathLog.of(server).tick(server);
		});
		ServerPlayConnectionEvents.JOIN.register((connection, sender, server) -> {
			DayTracker tracker = DayTracker.current();
			if (tracker != null) {
				tracker.onJoin(connection.player);
			}

			DeathLog.of(server).send(connection.player);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> DaysCommand.register(dispatcher));
	}
}
