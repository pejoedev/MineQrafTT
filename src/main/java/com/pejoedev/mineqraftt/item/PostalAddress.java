package com.pejoedev.mineqraftt.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Written onto a Postal Note or Void Address by a Signer: the MQTT address and who signed it. */
public record PostalAddress(String address, String senderName, String senderUuid) {
	public static final Codec<PostalAddress> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("address").forGetter(PostalAddress::address),
		Codec.STRING.fieldOf("sender_name").forGetter(PostalAddress::senderName),
		Codec.STRING.fieldOf("sender_uuid").forGetter(PostalAddress::senderUuid)
	).apply(i, PostalAddress::new));

	public static final StreamCodec<ByteBuf, PostalAddress> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, PostalAddress::address,
		ByteBufCodecs.STRING_UTF8, PostalAddress::senderName,
		ByteBufCodecs.STRING_UTF8, PostalAddress::senderUuid,
		PostalAddress::new
	);
}
