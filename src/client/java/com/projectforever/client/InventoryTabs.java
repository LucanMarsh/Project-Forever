package com.projectforever.client;

import com.projectforever.DeathCounts;
import com.projectforever.Milestones;
import com.projectforever.client.mixin.AbstractContainerScreenAccessor;
import com.projectforever.client.mixin.AbstractRecipeBookScreenAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;

/** Stacks the small tabs down the left side of the survival inventory, starting at its top corner. */
final class InventoryTabs {
	private static final int GAP = 2;
	private static final int PADDING = 4;
	private static final int ICON_SIZE = 16;
	private static final int CONTENT_X = PADDING + ICON_SIZE + 2;
	private static final int ROW_HEIGHT = 9;
	private static final float TEXT_SCALE = 0.75F;
	private static final int BACKGROUND = 0xFFC6C6C6;
	private static final int BORDER = 0xFF000000;
	private static final int LIGHT_EDGE = 0xFFFFFFFF;
	private static final int DARK_EDGE = 0xFF555555;

	private InventoryTabs() {
	}

	static void draw(InventoryScreen screen, Minecraft client, GuiGraphicsExtractor graphics) {
		Milestones milestones = Milestones.clientCopy;
		if (milestones == null || client.player == null) {
			return;
		}

		List<InventoryTab> tabs = new ArrayList<>();
		tabs.add(new ArmorTab(milestones));
		AbstractContainerScreenAccessor bounds = (AbstractContainerScreenAccessor) screen;
		int y = bounds.getTopPos();
		// The open recipe book takes the space beside the inventory. Only the armour tab fits above it.
		if (((AbstractRecipeBookScreenAccessor) screen).getRecipeBookComponent().isVisible()) {
			y -= height(tabs.getFirst(), TEXT_SCALE) + GAP;
		} else {
			tabs.add(new DaysTab(milestones));
			DeathCounts deaths = DeathCounts.clientCopy;
			if (deaths != null) {
				tabs.add(new DeathsTab(deaths, client.player.getUUID()));
			}
		}

		Font font = client.font;
		int space = bounds.getLeftPos() - GAP - CONTENT_X - PADDING;
		int contentWidth = tabs.stream().mapToInt(tab -> Mth.ceil(tab.contentWidth(font) * textScale(tab, font, space))).max().orElse(0);
		int width = CONTENT_X + contentWidth + PADDING;
		int x = bounds.getLeftPos() - width - GAP;
		for (InventoryTab tab : tabs) {
			float scale = textScale(tab, font, space);
			int height = height(tab, scale);
			drawFrame(graphics, x, y, width, height);
			graphics.fakeItem(tab.icon(), x + PADDING, y + (height - ICON_SIZE) / 2);
			graphics.pose().pushMatrix();
			graphics.pose().translate(x + CONTENT_X, y + PADDING);
			graphics.pose().scale(scale, scale);
			tab.drawContent(graphics, font, 0, 0, Mth.floor(contentWidth / scale), Math.round((height - 2 * PADDING) / scale));
			graphics.pose().popMatrix();
			if (graphics.mouseX() >= x && graphics.mouseX() < x + width && graphics.mouseY() >= y && graphics.mouseY() < y + height) {
				graphics.setComponentTooltipForNextFrame(font, tab.details(), graphics.mouseX(), graphics.mouseY());
			}

			y += height + GAP;
		}
	}

	/** Small windows leave less room beside the inventory, so long text shrinks further rather than being cut off. */
	private static float textScale(InventoryTab tab, Font font, int space) {
		return Math.min(TEXT_SCALE, (float) space / Math.max(1, tab.contentWidth(font)));
	}

	private static int height(InventoryTab tab, float scale) {
		return Math.max(ICON_SIZE, Mth.ceil(tab.rows() * ROW_HEIGHT * scale)) + 2 * PADDING;
	}

	private static void drawFrame(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fill(x, y, x + width, y + height, BORDER);
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, DARK_EDGE);
		graphics.fill(x + 1, y + 1, x + width - 2, y + height - 2, LIGHT_EDGE);
		graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, BACKGROUND);
	}
}
