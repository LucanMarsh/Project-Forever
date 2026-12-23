package com.projectforever.client;

import com.projectforever.DeathCounts;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Death counts, one row each, with this player first. */
record DeathsTab(List<DeathCounts.Entry> players, UUID self) implements InventoryTab {
	private static final int ROW_HEIGHT = 9;
	private static final int COLUMN_GAP = 5;
	private static final int MAX_ROWS = 5;

	DeathsTab(DeathCounts counts, UUID self) {
		this(
			counts.players().stream()
				.sorted(Comparator.comparing((DeathCounts.Entry entry) -> !entry.id().equals(self))
					.thenComparing(DeathCounts.Entry::name, String.CASE_INSENSITIVE_ORDER))
				.toList(),
			self
		);
	}

	@Override
	public ItemStack icon() {
		return new ItemStack(Items.SKELETON_SKULL);
	}

	@Override
	public int rows() {
		return Math.min(MAX_ROWS, this.players.size());
	}

	@Override
	public int contentWidth(Font font) {
		return this.players.stream()
			.limit(MAX_ROWS)
			.mapToInt(entry -> font.width(this.rowName(entry)) + COLUMN_GAP + font.width(String.valueOf(entry.deaths())))
			.max()
			.orElse(0);
	}

	@Override
	public void drawContent(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
		int rowY = y + (height - this.rows() * ROW_HEIGHT) / 2 + 1;
		for (DeathCounts.Entry entry : this.players.subList(0, this.rows())) {
			String deaths = String.valueOf(entry.deaths());
			graphics.text(font, this.rowName(entry), x, rowY, TEXT, false);
			graphics.text(font, deaths, x + width - font.width(deaths), rowY, TEXT, false);
			rowY += ROW_HEIGHT;
		}
	}

	@Override
	public List<Component> details() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.literal("Deaths"));
		this.players.forEach(entry -> lines.add(Component.literal(entry.name() + ": " + entry.deaths())));
		return lines;
	}

	private String rowName(DeathCounts.Entry entry) {
		return entry.id().equals(this.self) ? "You" : entry.name();
	}
}
