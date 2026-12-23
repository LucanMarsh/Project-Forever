package com.projectforever;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jspecify.annotations.Nullable;

/** Everyone's death count, sent to clients. Includes players who are offline. */
public record DeathCounts(List<Entry> players) implements CustomPacketPayload {
	public static final Type<DeathCounts> TYPE = new Type<>(ProjectForever.id("death_counts"));
	public static final StreamCodec<ByteBuf, DeathCounts> CODEC = Entry.STREAM_CODEC
		.apply(ByteBufCodecs.list())
		.map(DeathCounts::new, DeathCounts::players);

	/** What the connected server last told this client. Null when the server does not run the mod. */
	public static volatile @Nullable DeathCounts clientCopy;

	@Override
	public Type<DeathCounts> type() {
		return TYPE;
	}

	public record Entry(UUID id, String name, int deaths) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(
			i -> i.group(
					UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Entry::id),
					Codec.STRING.fieldOf("name").forGetter(Entry::name),
					Codec.INT.fieldOf("deaths").forGetter(Entry::deaths)
				)
				.apply(i, Entry::new)
		);
		static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, Entry::id,
			ByteBufCodecs.STRING_UTF8, Entry::name,
			ByteBufCodecs.VAR_INT, Entry::deaths,
			Entry::new
		);
	}
}
