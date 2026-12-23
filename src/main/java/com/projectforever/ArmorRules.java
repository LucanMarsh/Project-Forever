package com.projectforever;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Decides which armour a player may wear. */
public final class ArmorRules {
	private ArmorRules() {
	}

	/** True for armour whose stage is not unlocked yet, and for armour that belongs to no stage at all. */
	public static boolean isLocked(Player player, ItemStack stack) {
		Milestones milestones = Milestones.forPlayer(player);
		if (milestones == null || !isArmor(stack)) {
			return false;
		}

		for (Stage stage : Stage.values()) {
			if (stack.is(stage.armor)) {
				return !milestones.isUnlocked(stage);
			}
		}

		return true;
	}

	public static void explain(ServerPlayer player, ItemStack stack) {
		player.sendOverlayMessage(lockedMessage(player, stack).withStyle(ChatFormatting.RED));
	}

	/** Catches armour that got on by another route, such as commands, creative mode or a lowered day count. */
	public static void removeLockedArmor(ServerPlayer player) {
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack worn = player.getItemBySlot(slot);
			if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && isLocked(player, worn)) {
				explain(player, worn);
				player.setItemSlot(slot, ItemStack.EMPTY);
				player.getInventory().placeItemBackInInventory(worn, Prediction.SERVER_ONLY);
			}
		}
	}

	private static boolean isArmor(ItemStack stack) {
		return stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR);
	}

	private static MutableComponent lockedMessage(ServerPlayer player, ItemStack stack) {
		Milestones milestones = Milestones.forPlayer(player);
		for (Stage stage : Stage.values()) {
			if (milestones != null && stack.is(stage.armor)) {
				long days = milestones.daysUntil(stage);
				return Component.empty().append(stack.getHoverName()).append(" unlocks in " + days + (days == 1 ? " day" : " days"));
			}
		}

		return Component.empty().append(stack.getHoverName()).append(" is not allowed on this server");
	}
}
