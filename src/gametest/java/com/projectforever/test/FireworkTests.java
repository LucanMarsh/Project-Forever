package com.projectforever.test;

import com.projectforever.DayTracker;
import com.projectforever.FireworkRules;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

public class FireworkTests {
	private static final int LIMIT = 10;
	private static final int CHEST_SLOTS = 27;
	private static final int FIRST_HOTBAR_SLOT = CHEST_SLOTS + 27;

	@GameTest
	public void shiftClickTakesOnlyTen(GameTestHelper helper) {
		withChest(helper, 64, (player, chest) -> {
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			check(helper, player, chest, LIMIT, 54, "first shift click");
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			check(helper, player, chest, LIMIT, 54, "second shift click");
		});
	}

	@GameTest
	public void hotbarKeyReturnsTheRestToTheChest(GameTestHelper helper) {
		withChest(helper, 64, (player, chest) -> {
			click(player, 0, 3, ContainerInput.SWAP);
			DayTracker.current().tick();
			check(helper, player, chest, LIMIT, 54, "hotbar key");
		});
	}

	@GameTest
	public void placingFromTheCursorStopsAtTen(GameTestHelper helper) {
		withChest(helper, 64, (player, chest) -> {
			click(player, 0, 0, ContainerInput.PICKUP);
			click(player, FIRST_HOTBAR_SLOT, 0, ContainerInput.PICKUP);
			helper.assertValueEqual(player.containerMenu.getCarried().getCount(), 54, "left on cursor");
			click(player, FIRST_HOTBAR_SLOT + 1, 0, ContainerInput.PICKUP);
			helper.assertValueEqual(player.containerMenu.getCarried().getCount(), 54, "left on cursor after a second slot");
			player.closeContainer();
			check(helper, player, chest, LIMIT, 54, "closing with rockets on the cursor");
		});
	}

	@GameTest
	public void tenRocketsCanStillBeMovedAround(GameTestHelper helper) {
		withChest(helper, 0, (player, chest) -> {
			player.getInventory().setItem(0, new ItemStack(Items.FIREWORK_ROCKET, LIMIT));
			player.closeContainer();
			player.inventoryMenu.clicked(36, 0, ContainerInput.QUICK_MOVE, player);
			helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "shift click could not move rockets within the inventory");
			player.inventoryMenu.clicked(9, 4, ContainerInput.SWAP, player);
			helper.assertValueEqual(player.getInventory().getItem(4).getCount(), LIMIT, "moved by hotbar key");
			player.inventoryMenu.clicked(40, 1, ContainerInput.PICKUP, player);
			helper.assertValueEqual(player.inventoryMenu.getCarried().getCount(), 5, "half picked up");
			player.inventoryMenu.clicked(41, 0, ContainerInput.PICKUP, player);
			helper.assertValueEqual(FireworkRules.rocketsIn(player.getInventory()), LIMIT, "rockets after splitting");
		});
	}

	@GameTest
	public void pickupLeavesTheRestOnTheGround(GameTestHelper helper) {
		withChest(helper, 0, (player, chest) -> {
			player.getInventory().setItem(0, new ItemStack(Items.FIREWORK_ROCKET, 7));
			ItemEntity dropped = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.FIREWORK_ROCKET, 20));
			dropped.setNoPickUpDelay();
			dropped.playerTouch(player);
			helper.assertValueEqual(FireworkRules.rocketsIn(player.getInventory()), LIMIT, "carried after pickup");
			helper.assertValueEqual(dropped.getItem().getCount(), 17, "left on the ground");
		});
	}

	@GameTest
	public void packedRocketsCount(GameTestHelper helper) {
		withChest(helper, 0, (player, chest) -> {
			ItemStack bundle = new ItemStack(Items.BUNDLE);
			bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStackTemplate(Items.FIREWORK_ROCKET, 8))));
			ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
			shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.FIREWORK_ROCKET, 64))));

			player.getInventory().setItem(0, bundle);
			chest.setItem(0, new ItemStack(Items.FIREWORK_ROCKET, 64));
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			check(helper, player, chest, LIMIT, 62, "with 8 in a bundle");

			chest.setItem(1, shulker);
			click(player, 1, 0, ContainerInput.QUICK_MOVE);
			helper.assertTrue(chest.getItem(1).is(Items.SHULKER_BOX), "a shulker box of rockets was taken from the chest");
			click(player, 1, 5, ContainerInput.SWAP);
			DayTracker.current().tick();
			helper.assertTrue(FireworkRules.rocketsIn(player.getInventory()) <= LIMIT, "a shulker box of rockets was kept");
			helper.assertValueEqual(rocketsIn(chest) + FireworkRules.rocketsIn(player.getInventory()), 62 + LIMIT + 64, "rockets in total");
		});
	}

	@GameTest
	public void otherItemsAreNotLimited(GameTestHelper helper) {
		withChest(helper, 0, (player, chest) -> {
			chest.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
			click(player, 0, 0, ContainerInput.QUICK_MOVE);
			helper.assertTrue(chest.getItem(0).isEmpty(), "cobblestone was limited");
		});
	}

	private static void withChest(GameTestHelper helper, int rockets, BiConsumer<ServerPlayer, SimpleContainer> test) {
		TestPlayers.with(helper.getLevel().getServer(), 2, 0, players -> {
			ServerPlayer player = players.getFirst();
			SimpleContainer chest = new SimpleContainer(CHEST_SLOTS);
			chest.setItem(0, new ItemStack(Items.FIREWORK_ROCKET, rockets));
			player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, chest), Component.literal("Chest")));
			test.accept(player, chest);
		});
		helper.succeed();
	}

	private static void click(ServerPlayer player, int slot, int button, ContainerInput input) {
		player.containerMenu.clicked(slot, button, input, player);
	}

	private static void check(GameTestHelper helper, ServerPlayer player, SimpleContainer chest, int carried, int inChest, String when) {
		helper.assertValueEqual(FireworkRules.rocketsIn(player.getInventory()), carried, "carried after " + when);
		helper.assertValueEqual(rocketsIn(chest), inChest, "in chest after " + when);
	}

	private static int rocketsIn(SimpleContainer chest) {
		int rockets = 0;
		for (ItemStack stack : chest.getItems()) {
			rockets += FireworkRules.rocketsIn(stack);
		}

		return rockets;
	}
}
