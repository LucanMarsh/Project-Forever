package com.projectforever.mixin;

import com.projectforever.TradeRules;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes banned trades that a villager was already offering before the mod was installed. */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@Inject(method = "getOffers", at = @At("RETURN"))
	private void projectforever$dropBannedTrades(CallbackInfoReturnable<MerchantOffers> cir) {
		cir.getReturnValue().removeIf(TradeRules::isBanned);
	}
}
