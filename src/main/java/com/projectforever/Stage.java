package com.projectforever;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The armour unlocks, weakest first. Which items belong to each one is set by its item tag. */
public enum Stage {
	LEATHER("leather", "Leather", 20, ChatFormatting.GOLD, Items.LEATHER_CHESTPLATE),
	COPPER("copper", "Copper", 30, ChatFormatting.RED, Items.COPPER_CHESTPLATE),
	GOLD("gold", "Gold", 45, ChatFormatting.YELLOW, Items.GOLDEN_CHESTPLATE),
	CHAINMAIL("chainmail", "Chainmail", 70, ChatFormatting.GRAY, Items.CHAINMAIL_CHESTPLATE),
	IRON("iron", "Iron", 110, ChatFormatting.WHITE, Items.IRON_CHESTPLATE),
	DIAMOND("diamond", "Diamond", 180, ChatFormatting.AQUA, Items.DIAMOND_CHESTPLATE),
	NETHERITE("netherite", "Netherite", 295, ChatFormatting.LIGHT_PURPLE, Items.NETHERITE_CHESTPLATE);

	public final String id;
	public final String title;
	/** Unlock day used when the config file is first written. Each wait is about 1.6 times the one before. */
	public final int defaultUnlockDay;
	public final ChatFormatting color;
	public final Item icon;
	public final TagKey<Item> armor;

	Stage(String id, String title, int defaultUnlockDay, ChatFormatting color, Item icon) {
		this.id = id;
		this.title = title;
		this.defaultUnlockDay = defaultUnlockDay;
		this.color = color;
		this.icon = icon;
		this.armor = TagKey.create(Registries.ITEM, ProjectForever.id(id + "_stage_armor"));
	}

	public Identifier advancement() {
		return ProjectForever.id(this.id);
	}
}
