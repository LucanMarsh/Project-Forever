package com.projectforever;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Time played together, saved with the world. */
public class TogetherTime extends SavedData {
	private static final Codec<TogetherTime> CODEC = RecordCodecBuilder.create(
		i -> i.group(
				Codec.LONG.fieldOf("ticks_together").forGetter(data -> data.ticks),
				Codec.INT.fieldOf("stages_announced").forGetter(data -> data.stagesAnnounced)
			)
			.apply(i, TogetherTime::new)
	);
	// Fabric API allows a null data fixer for modded saved data.
	public static final SavedDataType<TogetherTime> TYPE = new SavedDataType<>(
		ProjectForever.id("together_time"), () -> new TogetherTime(0L, 0), CODEC, null
	);

	private long ticks;
	private int stagesAnnounced;

	private TogetherTime(long ticks, int stagesAnnounced) {
		this.ticks = ticks;
		this.stagesAnnounced = stagesAnnounced;
	}

	public long ticks() {
		return this.ticks;
	}

	public void setTicks(long ticks) {
		this.ticks = ticks;
		this.setDirty();
	}

	public int stagesAnnounced() {
		return this.stagesAnnounced;
	}

	public void setStagesAnnounced(int stages) {
		this.stagesAnnounced = stages;
		this.setDirty();
	}
}
