package com.emuyx.geyserrefine.extension.translator;

import com.emuyx.geyserrefine.extension.SprintAssist;
import org.geysermc.geyser.entity.type.player.SessionPlayerEntity;
import org.geysermc.geyser.session.GeyserSession;
import org.geysermc.geyser.translator.protocol.PacketTranslator;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundSetHealthPacket;

/**
 * Wraps vanilla's health translator to restore a sprint that the server cancelled due to damage.
 * Only force sprint / the optional PvP compensation react; normal players are untouched.
 */
public class GeyserRefineSetHealthTranslator extends PacketTranslator<ClientboundSetHealthPacket> {

    private final PacketTranslator<ClientboundSetHealthPacket> delegate;

    public GeyserRefineSetHealthTranslator(PacketTranslator<ClientboundSetHealthPacket> delegate) {
        this.delegate = delegate;
    }

    @Override
    public void translate(GeyserSession session, ClientboundSetHealthPacket packet) {
        SessionPlayerEntity entity = session.getPlayerEntity();
        boolean wasSprinting = session.isSprinting();
        float oldHealth = entity == null ? 0f : entity.getHealth();

        delegate.translate(session, packet);

        SessionPlayerEntity updated = session.getPlayerEntity();
        if (wasSprinting && updated != null && updated.getHealth() < oldHealth) {
            SprintAssist.reassertAfterCombat(session, true);
        }
    }
}
