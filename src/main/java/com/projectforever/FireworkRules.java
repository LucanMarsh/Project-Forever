package com.projectforever;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jspecify.annotations.Nullable;

/** Limits how many firework rockets a player carries. Rockets inside carried bundles and shulker boxes count too. */
public final class FireworkRules {
	private FireworkRules() {
	}

	/** Rockets in the whole stack, including any packed inside it. */
	public static int rocketsIn(ItemStack stack) {
		if (stack.isEmpty()) {
			return 0;
		}

		return stack.is(Items.FIREWORK_ROCKET)
			? stack.getCount()
			: stack.getCount() * packedRockets(stack.get(DataComponents.BUNDLE_CONTENTS), stack.get(DataComponents.CONTAINER));
	}

	public static int rocketsIn(Inventory inventory) {
		int rockets = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			rockets += rocketsIn(inventory.getItem(i));
		}

		return rockets;
	}

	/**
	 * How many items of the stack could sit in a slot without passing the limit.
	 *
	 * @param inSlot what the slot holds now; it is either topped up or replaced, so its rockets do not count against the stack
	 */
	public static int amountThatFits(Inventory inventory, ItemStack stack, ItemStack inSlot) {
		Milestones milestones = Milestones.forPlayer(inventory.player);
		int rocketsEach = rocketsIn(stack) / Math.max(1, stack.getCount());
		if (milestones == null || rocketsEach == 0) {
			return Integer.MAX_VALUE;
		}

		int room = milestones.maxFireworks() - rocketsIn(inventory) + rocketsIn(inSlot);
		if (stack != inSlot && isAlreadyCarried(inventory, stack)) {
			room += rocketsIn(stack);
		}

		return Math.max(0, room / rocketsEach);
	}

	/** Catches rockets that got in by another route, such as hotbar keys or commands. */
	public static void removeExcess(ServerPlayer player) {
		Milestones milestones = Milestones.forPlayer(player);
		Inventory inventory = player.getInventory();
		int excess = milestones == null ? 0 : rocketsIn(inventory) - milestones.maxFireworks();
		if (excess <= 0) {
			return;
		}

		for (int i = inventory.getContainerSize() - 1; i >= 0 && excess > 0; i--) {
			ItemStack stack = inventory.getItem(i);
			if (stack.is(Items.FIREWORK_ROCKET)) {
				ItemStack removed = inventory.removeItem(i, excess);
				excess -= removed.getCount();
				putElsewhere(player, removed);
			}
		}

		for (int i = inventory.getContainerSize() - 1; i >= 0 && excess > 0; i--) {
			int packed = rocketsIn(inventory.getItem(i));
			if (packed > 0) {
				excess -= packed;
				putElsewhere(player, inventory.removeItemNoUpdate(i));
			}
		}

		explain(player, milestones);
	}

	/** Sets aside the part of a returning stack that would pass the limit, leaving the rest in {@code stack}. */
	public static void divertExcess(ServerPlayer player, ItemStack stack) {
		Milestones milestones = Milestones.forPlayer(player);
		int fits = amountThatFits(player.getInventory(), stack, ItemStack.EMPTY);
		if (milestones != null && fits < stack.getCount()) {
			putElsewhere(player, stack.split(stack.getCount() - fits));
			explain(player, milestones);
		}
	}

	/** Puts items back in the chest the player has open, or on the ground if there is none or it is full. */
	private static void putElsewhere(ServerPlayer player, ItemStack stack) {
		ItemStack remaining = stack;
		AbstractContainerMenu menu = player.containerMenu;
		if (menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof HopperMenu || menu instanceof DispenserMenu) {
			for (Slot slot : menu.slots) {
				if (slot.container != player.getInventory()) {
					remaining = slot.safeInsert(remaining);
				}
			}
		}

		if (!remaining.isEmpty()) {
			player.drop(remaining, false, Prediction.SERVER_ONLY);
		}
	}

	private static void explain(ServerPlayer player, Milestones milestones) {
		player.sendOverlayMessage(
			Component.literal("You can only carry " + milestones.maxFireworks() + " fireworks").withStyle(ChatFormatting.RED));
	}

	private static boolean isAlreadyCarried(Inventory inventory, ItemStack stack) {
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i) == stack) {
				return true;
			}
		}

		return false;
	}

	private static int packedRockets(@Nullable BundleContents bundle, @Nullable ItemContainerContents container) {
		int rockets = 0;
		if (bundle != null) {
			for (ItemStackTemplate item : bundle.items()) {
				rockets += rocketsIn(item);
			}
		}

		if (container != null) {
			for (ItemStackTemplate item : container.nonEmptyItems()) {
				rockets += rocketsIn(item);
			}
		}

		return rockets;
	}

	private static int rocketsIn(ItemStackTemplate item) {
		return item.typeHolder().value() == Items.FIREWORK_ROCKET
			? item.count()
			: item.count() * packedRockets(item.get(DataComponents.BUNDLE_CONTENTS), item.get(DataComponents.CONTAINER));
	}
}
