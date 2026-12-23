package com.projectforever.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.projectforever.DeathCounts;
import com.projectforever.Milestones;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Joins a dedicated server with the real client and takes pictures of the tracker and the unlock popup. */
public class ScreenTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				server.runCommand("gamemode survival @a");
				context.waitFor(client -> Milestones.clientCopy != null);
				context.waitTicks(20);
				clearToasts(context);
				inventoryPicture(context, "1-alone-paused");

				server.runCommand("gamerule immediate_respawn true");
				server.runCommand("execute as @a at @s run summon creeper ~1 ~ ~ {ignited:1b,Fuse:1,ExplosionRadius:10b}");
				context.waitTicks(40);
				context.takeScreenshot("0-creeper-achievement");
				server.runOnServer(s -> {
					ServerPlayer friend = TestPlayers.join(s, "LongestNameEver1");
					friend.awardStat(Stats.DEATHS, 12);
				});
				server.runCommand("days set 12");
				context.waitTicks(40);
				inventoryPicture(context, "2-counting-to-leather");

				server.runCommand("days set 90");
				context.waitTicks(150);
				clearToasts(context);
				tryToWearIron(context, server, connection, false);
				inventoryPicture(context, "3-counting-to-iron");

				popupPicture(context, server, 110, "4-iron-popup");
				tryToWearIron(context, server, connection, true);
				popupPicture(context, server, 295, "5-netherite-popup");
				inventoryPicture(context, "6-all-unlocked");

				server.runCommand("days set 181");
				context.waitTicks(40);
				deathsHoverPicture(context, "7-deaths-hover");
				recipeBookPicture(context, "8-recipe-book-open");
				clickRecipeBook(context, false);
				context.setScreen(() -> null);
				context.waitTick();
				windowPicture(context, 640, 480, "9-small-window");
				windowPicture(context, 1280, 720, "10-large-window");
			}
		}
	}

	private static void clearToasts(ClientGameTestContext context) {
		context.runOnClient(client -> client.gui.toastManager().clear());
	}

	private static void inventoryPicture(ClientGameTestContext context, String name) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.waitTicks(5);
		context.takeScreenshot(name);
		context.getInput().setCursorPos(230, 90);
		context.waitTicks(2);
		context.takeScreenshot(name + "-hover");
		context.setScreen(() -> null);
		context.waitTick();
	}

	private static void popupPicture(ClientGameTestContext context, TestDedicatedServerContext server, int days, String name) {
		server.runCommand("days set " + days);
		context.waitTicks(35);
		context.takeScreenshot(name);
		context.waitTicks(140);
		clearToasts(context);
	}

	private static void deathsHoverPicture(ClientGameTestContext context, String name) {
		int yourDeaths = context.computeOnClient(client -> DeathCounts.clientCopy.players().stream()
			.filter(entry -> entry.id().equals(client.player.getUUID()))
			.mapToInt(DeathCounts.Entry::deaths)
			.sum());
		if (yourDeaths != 1) {
			throw new AssertionError("Expected the client to know of 1 death but it has " + yourDeaths);
		}

		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().setCursorPos(230, 200);
		context.waitTicks(3);
		context.takeScreenshot(name);
		context.setScreen(() -> null);
		context.waitTick();
	}

	private static void windowPicture(ClientGameTestContext context, int width, int height, String name) {
		context.getInput().resizeWindow(width, height);
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().setCursorPos(width - 5, height - 5);
		context.waitTicks(3);
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(width, height));
		context.setScreen(() -> null);
		context.waitTick();
	}

	private static void recipeBookPicture(ClientGameTestContext context, String name) {
		clickRecipeBook(context, true);
		context.takeScreenshot(name);
		context.setScreen(() -> null);
		context.waitTick();
	}

	/** Opens the inventory and clicks the recipe book button, leaving the inventory open. */
	private static void clickRecipeBook(ClientGameTestContext context, boolean opens) {
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().setCursorPos(opens ? 478 : 632, 214);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		boolean open = context.computeOnClient(client -> client.player.getRecipeBook().isOpen(RecipeBookType.CRAFTING));
		if (open != opens) {
			throw new AssertionError("Recipe book open: " + open + ", expected: " + opens);
		}
	}

	private static void tryToWearIron(
		ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection, boolean expected
	) {
		server.runOnServer(s -> {
			connection.getServerPlayer().getInventory().clearContent();
			connection.getServerPlayer().getInventory().setItem(0, new ItemStack(Items.IRON_CHESTPLATE));
			connection.getServerPlayer().getInventory().setSelectedSlot(0);
		});
		context.waitTicks(10);
		context.getInput().lookAt(0.0F, -60.0F);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		boolean onServer = server.computeOnServer(s -> connection.getServerPlayer().getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE));
		boolean onClient = context.computeOnClient(c -> c.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE));
		if (onServer != expected || onClient != expected) {
			throw new AssertionError("Iron worn on server: " + onServer + ", on client: " + onClient + ", expected: " + expected);
		}
	}
}
