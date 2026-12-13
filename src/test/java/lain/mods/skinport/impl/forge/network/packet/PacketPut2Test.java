package lain.mods.skinport.impl.forge.network.packet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import lain.mods.skins.providers.CustomServerSettings;
import org.junit.Test;

public class PacketPut2Test
{

    private static CustomServerSettings roundTrip(CustomServerSettings settings)
    {
        ByteBuf buf = Unpooled.buffer();
        try
        {
            new PacketPut2(settings).writeToBuffer(buf);
            PacketPut2 decoded = new PacketPut2();
            decoded.readFromBuffer(buf);
            return decoded.settings;
        }
        finally
        {
            buf.release();
        }
    }

    @Test
    public void roundTripKeepsEnabledServerSettings()
    {
        CustomServerSettings settings = new CustomServerSettings(true, "http://192.168.0.19:8080/skins/%name%.png", "http://192.168.0.19:8080/capes/%auto%");
        assertEquals(settings, roundTrip(settings));
    }

    @Test
    public void roundTripKeepsDisabledSettings()
    {
        assertEquals(CustomServerSettings.DISABLED, roundTrip(CustomServerSettings.DISABLED));
        CustomServerSettings settings = new CustomServerSettings(false, "http://example.com/skins/%name%", "");
        assertEquals(settings, roundTrip(settings));
    }

    @Test
    public void truncatedHostBecomesDisabled()
    {
        ByteBuf buf = Unpooled.buffer();
        try
        {
            buf.writeBoolean(true);
            buf.writeShort(64);
            buf.writeBytes("http://example.com/skins/".getBytes(StandardCharsets.UTF_8));
            PacketPut2 decoded = new PacketPut2();
            decoded.readFromBuffer(buf);
            assertEquals(CustomServerSettings.DISABLED, decoded.settings);
            assertFalse(decoded.settings.isEnabled());
        }
        finally
        {
            buf.release();
        }
    }

    @Test
    public void emptyBufferBecomesDisabled()
    {
        ByteBuf buf = Unpooled.buffer();
        try
        {
            PacketPut2 decoded = new PacketPut2();
            decoded.readFromBuffer(buf);
            assertEquals(CustomServerSettings.DISABLED, decoded.settings);
        }
        finally
        {
            buf.release();
        }
    }

    @Test
    public void oversizedHostIsTruncatedToTheLimit()
    {
        StringBuilder host = new StringBuilder();
        for (int i = 0; i < PacketPut2.MAX_HOST_BYTES + 16; i++)
            host.append('a');
        CustomServerSettings settings = new CustomServerSettings(true, host.toString(), "http://example.com/capes/%name%");
        CustomServerSettings decoded = roundTrip(settings);
        assertEquals(PacketPut2.MAX_HOST_BYTES, decoded.getSkinHost().length());
        assertEquals(settings.getCapeHost(), decoded.getCapeHost());
    }

}
