package com.pejoedev.mineqraftt.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A recorded chat message: who said it, in which world and dimension, and what. */
public record SubtitleData(String playerUuid, String playerName, String worldName, String dimension, String message) {
	public static final Codec<SubtitleData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("player_uuid").forGetter(SubtitleData::playerUuid),
		Codec.STRING.fieldOf("player_name").forGetter(SubtitleData::playerName),
		Codec.STRING.fieldOf("world_name").forGetter(SubtitleData::worldName),
		Codec.STRING.fieldOf("dimension").forGetter(SubtitleData::dimension),
		Codec.STRING.fieldOf("message").forGetter(SubtitleData::message)
	).apply(i, SubtitleData::new));

	public static final StreamCodec<ByteBuf, SubtitleData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, SubtitleData::playerUuid,
		ByteBufCodecs.STRING_UTF8, SubtitleData::playerName,
		ByteBufCodecs.STRING_UTF8, SubtitleData::worldName,
		ByteBufCodecs.STRING_UTF8, SubtitleData::dimension,
		ByteBufCodecs.STRING_UTF8, SubtitleData::message,
		SubtitleData::new
	);
}
