package com.projectforever.client;

import com.projectforever.Milestones;
import com.projectforever.Stage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Days until the next armour unlocks. */
record ArmorTab(Milestones milestones, @Nullable Stage next) implements InventoryTab {
	private static final int BAR_OFFSET = 11;
	private static final int BAR_HEIGHT = 4;
	private static final int BAR_EMPTY = 0xFF373737;
	private static final int BAR_FILLED = 0xFF55C83C;

	ArmorTab(Milestones milestones) {
		this(milestones, milestones.nextStage());
	}

	@Override
	public ItemStack icon() {
		return new ItemStack((this.next == null ? Stage.NETHERITE : this.next).icon);
	}

	@Override
	public int contentWidth(Font font) {
		return font.width(this.label());
	}

	@Override
	public void drawContent(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
		if (this.next == null) {
			graphics.text(font, this.label(), x, y + (height - font.lineHeight) / 2 + 1, TEXT, false);
			return;
		}

		int top = y + (height - BAR_OFFSET - BAR_HEIGHT) / 2;
		graphics.text(font, this.label(), x, top, this.milestones.isCounting() ? TEXT : PAUSED_TEXT, false);
		int filled = (int) (width * this.milestones.ticksIntoStage(this.next) / this.milestones.stageTicks(this.next));
		int barY = top + BAR_OFFSET;
		graphics.fill(x, barY, x + width, barY + BAR_HEIGHT, BAR_EMPTY);
		graphics.fill(x, barY, x + filled, barY + BAR_HEIGHT, BAR_FILLED);
	}

	@Override
	public List<Component> details() {
		if (this.next == null) {
			return List.of(Component.literal("All armour unlocked"));
		}

		List<Component> lines = new ArrayList<>();
		lines.add(Component.literal(this.next.title + " armour in " + this.label()));
		if (!this.milestones.isCounting()) {
			lines.add(Component.literal(
				"Paused: " + this.milestones.playersOnline() + " of " + this.milestones.playersRequired() + " players online"));
		}

		return lines;
	}

	private String label() {
		return this.next == null ? "Unlocked" : InventoryTab.days(this.milestones.daysUntil(this.next));
	}
}
