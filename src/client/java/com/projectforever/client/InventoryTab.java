package com.projectforever.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One small box beside the inventory: an icon on the left and content to its right. */
interface InventoryTab {
	int TEXT = 0xFF404040;
	int PAUSED_TEXT = 0xFFA02020;

	ItemStack icon();

	/** Width the content needs at full text size, without the icon. */
	int contentWidth(Font font);

	/** Rows of text, which set the height of the tab. */
	default int rows() {
		return 1;
	}

	/** Draws at full text size. The caller shrinks it, so the width and height here are the space before shrinking. */
	void drawContent(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height);

	/** Shown while the mouse is over the tab. */
	List<Component> details();

	static String days(long days) {
		return days == 1 ? "1 day" : days + " days";
	}
}
