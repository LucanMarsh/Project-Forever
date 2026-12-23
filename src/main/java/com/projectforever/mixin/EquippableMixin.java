package com.projectforever.mixin;

import com.projectforever.ArmorRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Blocks right-clicking with locked armour in hand. */
@Mixin(Equippable.class)
abstract class EquippableMixin {
	@Inject(method = "swapWithEquipmentSlot", at = @At("HEAD"), cancellable = true)
	private void projectforever$blockRightClick(ItemStack inHand, Player player, CallbackInfoReturnable<InteractionResult> cir) {
		if (ArmorRules.isLocked(player, inHand)) {
			if (player instanceof ServerPlayer serverPlayer) {
				ArmorRules.explain(serverPlayer, inHand);
			}

			cir.setReturnValue(InteractionResult.FAIL);
		}
	}
}
