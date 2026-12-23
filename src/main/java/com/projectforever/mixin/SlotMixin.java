package com.projectforever.mixin;

import com.projectforever.FireworkRules;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops clicks and shift-clicks from putting more rockets into the player's inventory than allowed. */
@Mixin(Slot.class)
abstract class SlotMixin {
	@Shadow
	@Final
	public Container container;

	@Shadow
	public abstract ItemStack getItem();

	// Only empty slots are refused here. Refusing filled ones would also stop players taking rockets out of them,
	// and the stack size below already keeps those from growing.
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void projectforever$refuseWhenFull(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (this.container instanceof Inventory inventory
			&& this.getItem().isEmpty()
			&& FireworkRules.amountThatFits(inventory, stack, ItemStack.EMPTY) == 0) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"), cancellable = true)
	private void projectforever$limitStack(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		if (this.container instanceof Inventory inventory) {
			int fits = FireworkRules.amountThatFits(inventory, stack, this.getItem());
			if (fits < cir.getReturnValueI()) {
				cir.setReturnValue(fits);
			}
		}
	}
}
