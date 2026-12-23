package com.projectforever;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

/** Enchanted books have to be found, fished or enchanted. Villagers do not sell them. */
public final class TradeRules {
	private TradeRules() {
	}

	public static boolean isBanned(MerchantOffer offer) {
		return offer.getResult().is(Items.ENCHANTED_BOOK);
	}
}
