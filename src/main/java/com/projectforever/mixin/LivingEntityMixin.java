package com.projectforever.mixin;

import com.projectforever.ArmorRules;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes locked armour count as unwearable for players: armour slots, shift-click and dispensers. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Inject(method = "isEquippableInSlot", at = @At("HEAD"), cancellable = true)
	private void projectforever$blockArmorSlot(ItemStack stack, EquipmentSlot slot, CallbackInfoReturnable<Boolean> cir) {
		if (this.projectforever$isLocked(stack)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "canEquipWithDispenser", at = @At("HEAD"), cancellable = true)
	private void projectforever$blockDispenser(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (this.projectforever$isLocked(stack)) {
			cir.setReturnValue(false);
		}
	}

	/** Lets shift-click still move locked armour between the inventory and the hotbar. */
	@Inject(method = "getEquipmentSlotForItem", at = @At("HEAD"), cancellable = true)
	private void projectforever$treatAsPlainItem(ItemStack stack, CallbackInfoReturnable<EquipmentSlot> cir) {
		if (this.projectforever$isLocked(stack)) {
			cir.setReturnValue(EquipmentSlot.MAINHAND);
		}
	}

	@Unique
	private boolean projectforever$isLocked(ItemStack stack) {
		return (Object) this instanceof Player player && ArmorRules.isLocked(player, stack);
	}
}
