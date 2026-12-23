package com.projectforever.test;

import com.projectforever.ArmorRules;
import com.projectforever.DayTracker;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ArmorTests {
	private static final int CHEST_MENU_SLOT = 6;
	private static final int FIRST_HOTBAR_MENU_SLOT = 36;
	/** Every piece of player armour in the game, by the day it unlocks. */
	private static final Map<Integer, List<Item>> UNLOCKS = Map.of(
		20, List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS),
		30, List.of(Items.COPPER_HELMET, Items.COPPER_CHESTPLATE, Items.COPPER_LEGGINGS, Items.COPPER_BOOTS),
		45, List.of(Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS),
		70, List.of(Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS),
		110, List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.TURTLE_HELMET),
		180, List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
		295, List.of(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS)
	);

	@GameTest
	public void eachStageUnlocksOnlyItsArmor(GameTestHelper helper) {
		TestPlayers.with(helper.getLevel().getServer(), 2, 0, players -> {
			ServerPlayer player = players.getFirst();
			for (int days : new int[] {0, 19, 20, 29, 30, 44, 45, 69, 70, 109, 110, 179, 180, 294, 295}) {
				TestPlayers.setDays(days);
				UNLOCKS.forEach((unlockDay, items) -> {
					for (Item item : items) {
						checkLocked(helper, player, item, days < unlockDay, days);
					}
				});

				checkLocked(helper, player, Items.ELYTRA, false, days);
				checkLocked(helper, player, Items.SHIELD, false, days);
				checkLocked(helper, player, Items.CARVED_PUMPKIN, false, days);
			}
		});
		helper.succeed();
	}

	@GameTest
	public void everyWayOfWearingArmorIsBlocked(GameTestHelper helper) {
		TestPlayers.with(helper.getLevel().getServer(), 2, 0, players -> {
			ServerPlayer player = players.getFirst();
			for (int days : new int[] {109, 110}) {
				TestPlayers.setDays(days);
				boolean allowed = days == 110;

				hold(player, Items.IRON_CHESTPLATE);
				player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
				checkWorn(helper, player, allowed, "right click");

				hold(player, Items.IRON_CHESTPLATE);
				player.inventoryMenu.clicked(FIRST_HOTBAR_MENU_SLOT, 0, ContainerInput.QUICK_MOVE, player);
				checkWorn(helper, player, allowed, "shift click");

				hold(player, Items.IRON_CHESTPLATE);
				player.inventoryMenu.clicked(FIRST_HOTBAR_MENU_SLOT, 0, ContainerInput.PICKUP, player);
				player.inventoryMenu.clicked(CHEST_MENU_SLOT, 0, ContainerInput.PICKUP, player);
				checkWorn(helper, player, allowed, "click");
				player.inventoryMenu.setCarried(ItemStack.EMPTY);

				hold(player, Items.IRON_CHESTPLATE);
				player.inventoryMenu.clicked(CHEST_MENU_SLOT, 0, ContainerInput.SWAP, player);
				checkWorn(helper, player, allowed, "hotbar key");

				hold(player, Items.AIR);
				helper.assertValueEqual(player.canEquipWithDispenser(new ItemStack(Items.IRON_CHESTPLATE)), allowed, "dispenser at day " + days);

				player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
				DayTracker.current().tick();
				checkWorn(helper, player, allowed, "command");
				int kept = player.getInventory().countItem(Items.IRON_CHESTPLATE);
				helper.assertValueEqual(kept, 1, "chestplates kept after forced removal");
			}
		});
		helper.succeed();
	}

	private static void hold(ServerPlayer player, Item item) {
		player.getInventory().clearContent();
		player.getInventory().setSelectedSlot(0);
		player.getInventory().setItem(0, new ItemStack(item));
	}

	private static void checkWorn(GameTestHelper helper, ServerPlayer player, boolean expected, String how) {
		helper.assertValueEqual(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), expected, "worn by " + how);
	}

	private static void checkLocked(GameTestHelper helper, ServerPlayer player, Item item, boolean expected, int days) {
		helper.assertValueEqual(ArmorRules.isLocked(player, new ItemStack(item)), expected, item + " locked at day " + days);
	}
}
