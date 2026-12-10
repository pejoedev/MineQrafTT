package com.pejoedev.mineqraftt.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What a Reality Shard stands in for: the id of the unknown item and its original JSON. */
public record ShardData(String itemId, String originalJson) {
	public static final Codec<ShardData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("item").forGetter(ShardData::itemId),
		Codec.STRING.fieldOf("original").forGetter(ShardData::originalJson)
	).apply(i, ShardData::new));

	public static final StreamCodec<ByteBuf, ShardData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, ShardData::itemId,
		ByteBufCodecs.STRING_UTF8, ShardData::originalJson,
		ShardData::new
	);
}
