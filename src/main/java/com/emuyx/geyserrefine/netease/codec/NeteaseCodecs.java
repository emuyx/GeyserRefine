/*
 * Copyright (c) 2026 GeyserRefine contributors
 * Released under the MIT License.
 */

package com.emuyx.geyserrefine.netease.codec;

import com.emuyx.geyserrefine.netease.codec.packet.ConfirmSkinPacket;
import com.emuyx.geyserrefine.netease.codec.packet.NeteaseJsonPacket;
import com.emuyx.geyserrefine.netease.codec.packet.PyRpcPacket;
import com.emuyx.geyserrefine.netease.codec.packet.SetDimensionLocalTimePacket;
import com.emuyx.geyserrefine.netease.codec.packet.StoreBuySuccessPacket;
import com.emuyx.geyserrefine.netease.codec.serializer.ConfirmSkinSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseAnimateSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseBiomeDefinitionListSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseClientCacheBlobStatusSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseCommandRequestSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseContainerOpenSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseEnchantOptionsSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseJsonSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteasePlayerAuthInputSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseResourcePackClientResponseSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseResourcePackStackSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseSetPlayerInventoryOptionsSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.NeteaseTextSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.PyRpcSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.SetDimensionLocalTimeSerializer;
import com.emuyx.geyserrefine.netease.codec.serializer.StoreBuySuccessSerializer;
import com.emuyx.geyserrefine.netease.protocol.NeteaseContainers;
import com.emuyx.geyserrefine.netease.protocol.NeteaseParticles;
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodec;
import org.cloudburstmc.protocol.bedrock.codec.EntityDataTypeMap;
import org.cloudburstmc.protocol.bedrock.codec.v291.serializer.LevelEventSerializer_v291;
import org.cloudburstmc.protocol.bedrock.codec.v361.serializer.ClientCacheStatusSerializer_v361;
import org.cloudburstmc.protocol.bedrock.codec.v819.Bedrock_v819;
import org.cloudburstmc.protocol.bedrock.codec.v860.Bedrock_v860;
import org.cloudburstmc.protocol.bedrock.codec.v898.Bedrock_v898;
import org.cloudburstmc.protocol.bedrock.data.EncodingSettings;
import org.cloudburstmc.protocol.bedrock.data.PacketRecipient;
import org.cloudburstmc.protocol.bedrock.packet.AnimatePacket;
import org.cloudburstmc.protocol.bedrock.codec.BedrockCodecHelper;
import org.cloudburstmc.protocol.bedrock.packet.BiomeDefinitionListPacket;
import org.cloudburstmc.protocol.bedrock.packet.ClientCacheBlobStatusPacket;
import org.cloudburstmc.protocol.bedrock.packet.ClientCacheStatusPacket;
import org.cloudburstmc.protocol.bedrock.packet.CommandRequestPacket;
import org.cloudburstmc.protocol.bedrock.packet.ContainerOpenPacket;
import org.cloudburstmc.protocol.bedrock.packet.LevelEventPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlayerAuthInputPacket;
import org.cloudburstmc.protocol.bedrock.packet.PlayerEnchantOptionsPacket;
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackClientResponsePacket;
import org.cloudburstmc.protocol.bedrock.packet.ResourcePackStackPacket;
import org.cloudburstmc.protocol.bedrock.packet.SetPlayerInventoryOptionsPacket;
import org.cloudburstmc.protocol.bedrock.packet.TextPacket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NetEase Bedrock codecs.
 *
 * <p>NetEase clients speak RakNet protocol 8 and report the vanilla protocol numbers of the
 * Bedrock version they are based on (1.21.93, 1.21.124 and 1.21.130). The wire format is close
 * to vanilla but several packets have extra fields or shifted flag bits.</p>
 */
public final class NeteaseCodecs {

    private static final Map<Integer, BedrockCodec> CODECS = new ConcurrentHashMap<>();

    static {
        register(build(Bedrock_v819.CODEC, 819));
        register(build(Bedrock_v860.CODEC, 860));
        register(build(Bedrock_v898.CODEC, 898));
    }

    private static void register(BedrockCodec codec) {
        CODECS.put(codec.getProtocolVersion(), codec);
    }

    public static BedrockCodec get(int protocolVersion) {
        return CODECS.get(protocolVersion);
    }

    private static BedrockCodec build(BedrockCodec base, int protocolVersion) {
        // NetEase clients shift particle ids after SNEEZE by one (Nukkit-MOT Particle#getMultiversionId).
        // Build the shifted maps once and reuse them for every helper of this codec.
        NeteaseParticles.Maps particleMaps = NeteaseParticles.build(base);
        EntityDataTypeMap particleEntityData = particleMaps == null ? null
            : NeteaseParticles.shiftedEntityData(base.createHelper(), particleMaps.particles());

        BedrockCodec.Builder builder = base.toBuilder()
            .raknetProtocolVersion(8)
            .helper(() -> {
                BedrockCodecHelper helper = base.createHelper();
                helper.setEncodingSettings(EncodingSettings.CLIENT);
                NeteaseContainers.install(helper);
                NeteaseParticles.installEntityData(helper, particleEntityData);
                return helper;
            })
            .updateSerializer(PlayerAuthInputPacket.class, NeteasePlayerAuthInputSerializer.INSTANCE)
            .updateSerializer(TextPacket.class, protocolVersion >= 898 ? NeteaseTextSerializer.V898 : NeteaseTextSerializer.LEGACY)
            .updateSerializer(ClientCacheStatusPacket.class, ClientCacheStatusSerializer_v361.INSTANCE)
            .updateSerializer(ClientCacheBlobStatusPacket.class,
                NeteaseClientCacheBlobStatusSerializer.INSTANCE)
            .updateSerializer(PlayerEnchantOptionsPacket.class, NeteaseEnchantOptionsSerializer.INSTANCE)
            // NetEase has a status 5 (DOWNLOAD_FAILED) that Cloudburst's Status enum lacks.
            .updateSerializer(ResourcePackClientResponsePacket.class,
                NeteaseResourcePackClientResponseSerializer.INSTANCE);

        if (particleMaps != null) {
            builder.updateSerializer(LevelEventPacket.class,
                new LevelEventSerializer_v291(particleMaps.levelEvents()));
        }

        if (protocolVersion >= 860) {
            builder.updateSerializer(BiomeDefinitionListPacket.class, NeteaseBiomeDefinitionListSerializer.V860.INSTANCE);
            builder.updateSerializer(ContainerOpenPacket.class, NeteaseContainerOpenSerializer.INSTANCE);
            builder.updateSerializer(SetPlayerInventoryOptionsPacket.class, NeteaseSetPlayerInventoryOptionsSerializer.INSTANCE);
        } else {
            builder.updateSerializer(BiomeDefinitionListPacket.class, NeteaseBiomeDefinitionListSerializer.V819.INSTANCE);
        }

        if (protocolVersion >= 898) {
            builder.updateSerializer(AnimatePacket.class, NeteaseAnimateSerializer.INSTANCE);
            builder.updateSerializer(CommandRequestPacket.class, NeteaseCommandRequestSerializer.INSTANCE);
            builder.updateSerializer(ResourcePackStackPacket.class, NeteaseResourcePackStackSerializer.INSTANCE);
        }

        builder
            .registerPacket(PyRpcPacket::new, PyRpcSerializer.INSTANCE, PyRpcPacket.PACKET_ID, PacketRecipient.BOTH)
            .registerPacket(StoreBuySuccessPacket::new, StoreBuySuccessSerializer.INSTANCE,
                StoreBuySuccessPacket.PACKET_ID, PacketRecipient.BOTH)
            .registerPacket(NeteaseJsonPacket::new, NeteaseJsonSerializer.INSTANCE,
                NeteaseJsonPacket.PACKET_ID, PacketRecipient.BOTH)
            .registerPacket(SetDimensionLocalTimePacket::new, SetDimensionLocalTimeSerializer.INSTANCE,
                SetDimensionLocalTimePacket.PACKET_ID, PacketRecipient.CLIENT)
            .registerPacket(ConfirmSkinPacket::new, ConfirmSkinSerializer.INSTANCE,
                ConfirmSkinPacket.PACKET_ID, PacketRecipient.CLIENT);

        return builder.build();
    }

    private NeteaseCodecs() {
    }
}
