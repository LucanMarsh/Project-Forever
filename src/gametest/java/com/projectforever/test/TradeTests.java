package com.projectforever.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public class TradeTests {
	private static final int LIBRARIANS_PER_LEVEL = 20;

	@GameTest
	public void librariansOfferOtherTradesInsteadOfEnchantedBooks(GameTestHelper helper) {
		for (int level = 1; level <= 5; level++) {
			for (int i = 0; i < LIBRARIANS_PER_LEVEL; i++) {
				MerchantOffers offers = librarian(helper, level).getOffers();
				helper.assertValueEqual(enchantedBooks(offers), 0L, "enchanted books offered at level " + level);
				helper.assertValueEqual(offers.size(), 2, "trades offered at level " + level);
			}
		}

		helper.succeed();
	}

	@GameTest
	public void librariansFromBeforeTheRuleLoseTheirEnchantedBooks(GameTestHelper helper) {
		MerchantOffers saved = new MerchantOffers();
		saved.add(new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.ENCHANTED_BOOK), 12, 1, 0.2F));
		saved.add(new MerchantOffer(new ItemCost(Items.EMERALD, 9), new ItemStack(Items.BOOKSHELF), 12, 1, 0.05F));
		Villager librarian = librarian(helper, 1);
		librarian.setOffers(saved);
		helper.assertValueEqual(enchantedBooks(librarian.getOffers()), 0L, "enchanted books kept");
		helper.assertValueEqual(librarian.getOffers().size(), 1, "other trades kept");
		helper.succeed();
	}

	private static Villager librarian(GameTestHelper helper, int level) {
		Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, BlockPos.ZERO);
		villager.setVillagerData(villager.getVillagerData()
			.withProfession(helper.getLevel().registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(VillagerProfession.LIBRARIAN))
			.withLevel(level));
		return villager;
	}

	private static long enchantedBooks(MerchantOffers offers) {
		return offers.stream().filter(offer -> offer.getResult().is(Items.ENCHANTED_BOOK)).count();
	}
}
