package com.projectforever.mixin;

import com.projectforever.TradeRules;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turns banned trades down when a villager picks what to offer. The game then picks another trade instead. */
@Mixin(VillagerTrade.class)
abstract class VillagerTradeMixin {
	@Inject(method = "getOffer", at = @At("RETURN"), cancellable = true)
	private void projectforever$refuseBannedTrade(LootContext context, CallbackInfoReturnable<MerchantOffer> cir) {
		MerchantOffer offer = cir.getReturnValue();
		if (offer != null && TradeRules.isBanned(offer)) {
			cir.setReturnValue(null);
		}
	}
}
