package lain.mods.skins.providers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CustomServerSettingsTest
{

    private static final CustomServerSettings CLIENT = new CustomServerSettings(true, "http://client.example/skins/%name%.png", "http://client.example/capes/%name%.png");
    private static final CustomServerSettings SERVER = new CustomServerSettings(true, "http://server.example/skins/%name%.png", "http://server.example/capes/%name%.png");

    @Test
    public void enabledServerSettingsWinOverClientSettings()
    {
        assertSame(SERVER, CustomServerSettings.resolve(SERVER, CLIENT));
    }

    @Test
    public void disabledServerSettingsFallBackToClientSettings()
    {
        CustomServerSettings server = new CustomServerSettings(false, "http://server.example/skins/%name%.png", "");
        assertSame(CLIENT, CustomServerSettings.resolve(server, CLIENT));
        assertSame(CLIENT, CustomServerSettings.resolve(CustomServerSettings.DISABLED, CLIENT));
    }

    @Test
    public void missingServerSettingsFallBackToClientSettings()
    {
        assertSame(CLIENT, CustomServerSettings.resolve(null, CLIENT));
    }

    @Test
    public void missingSettingsBecomeDisabled()
    {
        CustomServerSettings resolved = CustomServerSettings.resolve(null, null);
        assertEquals(CustomServerSettings.DISABLED, resolved);
        assertFalse(resolved.isEnabled());
        assertEquals("", resolved.getSkinHost());
        assertEquals("", resolved.getCapeHost());
    }

    @Test
    public void enabledServerSettingsWinEvenWithEmptyHosts()
    {
        CustomServerSettings server = new CustomServerSettings(true, "", "");
        assertSame(server, CustomServerSettings.resolve(server, CLIENT));
    }

    @Test
    public void nullHostsBecomeEmptyStrings()
    {
        CustomServerSettings settings = new CustomServerSettings(true, null, null);
        assertEquals("", settings.getSkinHost());
        assertEquals("", settings.getCapeHost());
    }

    @Test
    public void storeStartsFromClientThenServerOverridesThenClearRestoresClient()
    {
        CustomServerSettingsStore store = new CustomServerSettingsStore();
        assertEquals(CustomServerSettings.DISABLED, store.getEffective());
        assertFalse(store.hasServerOverride());

        store.setClient(CLIENT);
        assertSame(CLIENT, store.getEffective());
        assertFalse(store.hasServerOverride());

        assertTrue(store.setServer(SERVER));
        assertSame(SERVER, store.getEffective());
        assertTrue(store.hasServerOverride());

        assertFalse(store.setServer(SERVER));
        assertSame(SERVER, store.getEffective());

        assertTrue(store.clearServer());
        assertSame(CLIENT, store.getEffective());
        assertFalse(store.hasServerOverride());

        assertFalse(store.clearServer());
        assertSame(CLIENT, store.getEffective());
    }

    @Test
    public void storeDisabledServerKeepsClientSettings()
    {
        CustomServerSettingsStore store = new CustomServerSettingsStore();
        store.setClient(CLIENT);

        assertFalse(store.setServer(CustomServerSettings.DISABLED));
        assertSame(CLIENT, store.getEffective());
        assertFalse(store.hasServerOverride());
    }

    @Test
    public void storeClientChangeWaitsBehindAnActiveServerOverride()
    {
        CustomServerSettingsStore store = new CustomServerSettingsStore();
        CustomServerSettings otherClient = new CustomServerSettings(true, "http://other.example/skins/%name%.png", "");
        store.setClient(CLIENT);
        store.setServer(SERVER);

        store.setClient(otherClient);
        assertSame(SERVER, store.getEffective());

        store.clearServer();
        assertSame(otherClient, store.getEffective());
    }

}
