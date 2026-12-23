package com.projectforever.mixin;

import com.projectforever.FireworkRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Limits rockets that arrive without a click: pickups, {@code /give}, and items returned when a screen closes. */
@Mixin(Inventory.class)
abstract class InventoryMixin {
	@Shadow
	@Final
	public Player player;

	@Shadow
	public abstract boolean add(int slot, ItemStack stack);

	@Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
	private void projectforever$addOnlyWhatFits(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		int fits = FireworkRules.amountThatFits((Inventory) (Object) this, stack, ItemStack.EMPTY);
		if (fits >= stack.getCount()) {
			return;
		}

		if (fits == 0) {
			cir.setReturnValue(false);
			return;
		}

		ItemStack allowed = stack.split(fits);
		boolean added = this.add(slot, allowed);
		stack.grow(allowed.getCount());
		cir.setReturnValue(added);
	}

	// The game ignores a refused add() here and the items would vanish, so the excess is moved elsewhere first.
	@Inject(
		method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)V",
		at = @At("HEAD")
	)
	private void projectforever$divertExcess(ItemStack stack, boolean sendPacket, Prediction prediction, CallbackInfo ci) {
		if (this.player instanceof ServerPlayer serverPlayer) {
			FireworkRules.divertExcess(serverPlayer, stack);
		}
	}
}
