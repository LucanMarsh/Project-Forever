package com.projectforever.client;

import com.projectforever.Milestones;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Total days played together. */
record DaysTab(long days) implements InventoryTab {
	DaysTab(Milestones milestones) {
		this(milestones.daysTogether());
	}

	@Override
	public ItemStack icon() {
		return new ItemStack(Items.CLOCK);
	}

	@Override
	public int contentWidth(Font font) {
		return font.width(this.label());
	}

	@Override
	public void drawContent(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
		graphics.text(font, this.label(), x, y + (height - font.lineHeight) / 2 + 1, TEXT, false);
	}

	@Override
	public List<Component> details() {
		return List.of(Component.literal(InventoryTab.days(this.days) + " played together"));
	}

	private String label() {
		return "Day " + this.days;
	}
}
