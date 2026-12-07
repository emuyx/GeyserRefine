/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease.codec.serializer;

import com.emuyx.geyserrefine.netease.codec.packet.StoreBuySuccessPacket;
import io.netty.buffer.ByteBuf;
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodecHelper;
import org.cloudburstmc.protocol.bedrock.codec.BedrockPacketSerializer;

public final class StoreBuySuccessSerializer implements BedrockPacketSerializer<StoreBuySuccessPacket> {

    public static final StoreBuySuccessSerializer INSTANCE = new StoreBuySuccessSerializer();

    @Override
    public void serialize(ByteBuf buffer, BedrockCodecHelper helper, StoreBuySuccessPacket packet) {
        // Not used by the bridge.
    }

    @Override
    public void deserialize(ByteBuf buffer, BedrockCodecHelper helper, StoreBuySuccessPacket packet) {
        buffer.skipBytes(buffer.readableBytes());
    }

    private StoreBuySuccessSerializer() {
    }
}
