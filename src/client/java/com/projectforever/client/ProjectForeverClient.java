package com.projectforever.client;

import com.projectforever.DeathCounts;
import com.projectforever.Milestones;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public class ProjectForeverClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(Milestones.TYPE, (milestones, context) -> Milestones.clientCopy = milestones);
		ClientPlayNetworking.registerGlobalReceiver(DeathCounts.TYPE, (counts, context) -> DeathCounts.clientCopy = counts);
		ClientPlayConnectionEvents.DISCONNECT.register((connection, client) -> {
			Milestones.clientCopy = null;
			DeathCounts.clientCopy = null;
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof InventoryScreen inventory) {
				ScreenEvents.afterBackground(screen).register((s, graphics) -> InventoryTabs.draw(inventory, client, graphics));
			}
		});
	}
}
