package lain.mods.skinport.impl.forge.network.packet;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import io.netty.buffer.ByteBuf;
import lain.mods.skinport.impl.forge.network.NetworkPacket;
import lain.mods.skinport.init.forge.ForgeSkinPort;
import lain.mods.skins.providers.CustomServerSettings;
import net.minecraft.entity.player.EntityPlayerMP;

public class PacketPut2 extends NetworkPacket
{

    static final int MAX_HOST_BYTES = 2048;

    CustomServerSettings settings = CustomServerSettings.DISABLED;

    public PacketPut2()
    {
    }

    public PacketPut2(CustomServerSettings settings)
    {
        if (settings != null)
            this.settings = settings;
    }

    @Override
    public void handlePacketClient()
    {
        ForgeSkinPort.applyServerCustomServerSettings(settings);
    }

    @Override
    public void handlePacketServer(EntityPlayerMP player)
    {
    }

    @Override
    public void readFromBuffer(ByteBuf buf)
    {
        if (!buf.isReadable())
        {
            settings = CustomServerSettings.DISABLED;
            return;
        }
        boolean enabled = buf.readBoolean();
        String skinHost = readHost(buf);
        String capeHost = skinHost == null ? null : readHost(buf);
        if (skinHost == null || capeHost == null)
        {
            settings = CustomServerSettings.DISABLED;
            return;
        }
        settings = new CustomServerSettings(enabled, skinHost, capeHost);
    }

    @Override
    public void writeToBuffer(ByteBuf buf)
    {
        buf.writeBoolean(settings.isEnabled());
        writeHost(buf, settings.getSkinHost());
        writeHost(buf, settings.getCapeHost());
    }

    private static void writeHost(ByteBuf buf, String host)
    {
        byte[] bytes = host.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_HOST_BYTES)
            bytes = Arrays.copyOf(bytes, MAX_HOST_BYTES);
        buf.writeShort(bytes.length);
        buf.writeBytes(bytes);
    }

    private static String readHost(ByteBuf buf)
    {
        if (buf.readableBytes() < 2)
            return null;
        int length = buf.readUnsignedShort();
        if (length > buf.readableBytes())
            return null;
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

}
