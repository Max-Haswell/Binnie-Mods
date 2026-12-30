package binnie.core.network;

import org.apache.logging.log4j.Level;

import binnie.core.AbstractMod;
import binnie.core.network.packet.MessageBinnie;
import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public abstract class BinniePacketHandler implements IMessageHandler<MessageBinnie, IMessage> {

    private IPacketProvider provider;

    public BinniePacketHandler(AbstractMod mod) {
        setProvider(mod);
    }

    public void setProvider(IPacketProvider provider) {
        this.provider = provider;
    }

    @Override
    public IMessage onMessage(MessageBinnie message, MessageContext ctx) {
        int packetId = message.id;
        try {
            if (provider == null) {
                FMLLog.warning("[Binnie] Received packet id %s but no packet provider is registered", packetId);
                return null;
            }
            IPacketID[] packetIds = provider.getPacketIDs();
            if (packetIds != null) {
                for (IPacketID id : packetIds) {
                    if (id.ordinal() == packetId) {
                        id.onMessage(message, ctx);
                        return null;
                    }
                }
            }
            // Unknown ids usually mean the two sides run different mod versions (or a forged packet);
            // surface them in the log instead of silently dropping them.
            FMLLog.warning(
                    "[Binnie] Received unknown packet id %s on channel %s; ignoring",
                    packetId,
                    provider.getChannel());
        } catch (Exception ex) {
            FMLLog.log(
                    Level.ERROR,
                    ex,
                    "[Binnie] Failed to process packet id %s on channel %s",
                    packetId,
                    provider == null ? "?" : provider.getChannel());
            throw new RuntimeException(ex);
        }
        return null;
    }
}
