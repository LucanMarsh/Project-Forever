package com.projectforever;

import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** A snapshot of the shared progress and rules. The server sends it to clients so both sides agree on what is locked. */
public record Milestones(long ticksTogether, List<Integer> unlockDays, int maxFireworks, int playersOnline, int playersRequired)
	implements CustomPacketPayload {
	public static final long TICKS_PER_DAY = 24000L;
	public static final Type<Milestones> TYPE = new Type<>(ProjectForever.id("milestones"));
	public static final StreamCodec<ByteBuf, Milestones> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_LONG, Milestones::ticksTogether,
		ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Milestones::unlockDays,
		ByteBufCodecs.VAR_INT, Milestones::maxFireworks,
		ByteBufCodecs.VAR_INT, Milestones::playersOnline,
		ByteBufCodecs.VAR_INT, Milestones::playersRequired,
		Milestones::new
	);

	/** What the connected server last told this client. Null when the server does not run the mod. */
	public static volatile @Nullable Milestones clientCopy;

	/** The rules that apply to this player, or null if there are none. */
	public static @Nullable Milestones forPlayer(Player player) {
		return player.level().isClientSide() ? clientCopy : DayTracker.currentMilestones();
	}

	public long daysTogether() {
		return this.ticksTogether / TICKS_PER_DAY;
	}

	/** How many stages have been unlocked, from 0 to all of them. */
	public int stagesUnlocked() {
		int unlocked = 0;
		while (unlocked < this.unlockDays.size() && this.ticksTogether >= this.unlockTick(unlocked)) {
			unlocked++;
		}

		return unlocked;
	}

	public boolean isUnlocked(Stage stage) {
		return stage.ordinal() < this.stagesUnlocked();
	}

	public @Nullable Stage nextStage() {
		int unlocked = this.stagesUnlocked();
		return unlocked < Stage.values().length ? Stage.values()[unlocked] : null;
	}

	/** Days until the stage unlocks, rounded up so it only reads 0 once it is unlocked. */
	public long daysUntil(Stage stage) {
		long ticksLeft = Math.max(0L, this.unlockTick(stage.ordinal()) - this.ticksTogether);
		return Math.ceilDiv(ticksLeft, TICKS_PER_DAY);
	}

	/** Ticks counted since the previous unlock, or since the start for the first stage. */
	public long ticksIntoStage(Stage stage) {
		return Math.clamp(this.ticksTogether - this.startTick(stage), 0L, this.stageTicks(stage));
	}

	/** Length of the wait between the previous unlock and this one. */
	public long stageTicks(Stage stage) {
		return this.unlockTick(stage.ordinal()) - this.startTick(stage);
	}

	public boolean isCounting() {
		return this.playersOnline >= this.playersRequired;
	}

	private long startTick(Stage stage) {
		return stage.ordinal() == 0 ? 0L : this.unlockTick(stage.ordinal() - 1);
	}

	private long unlockTick(int stageIndex) {
		return this.unlockDays.get(stageIndex) * TICKS_PER_DAY;
	}

	@Override
	public Type<Milestones> type() {
		return TYPE;
	}
}
