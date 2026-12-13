package lain.mods.skins.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.UUID;
import java.util.function.Consumer;
import lain.mods.skins.api.interfaces.IPlayerProfile;
import lain.mods.skins.api.interfaces.ISkin;
import lain.mods.skins.api.interfaces.ISkinProvider;
import lain.mods.skins.api.interfaces.ISkinProviderService;
import lain.mods.skins.impl.SkinData;
import lain.mods.skins.providers.CustomServerSettings;
import lain.mods.skins.providers.CustomServerSettingsStore;
import org.junit.Test;

public class SkinProviderInvalidationTest
{

    private static IPlayerProfile profile()
    {
        return new IPlayerProfile()
        {

            @Override
            public Object getOriginal()
            {
                return null;
            }

            @Override
            public UUID getPlayerID()
            {
                return UUID.fromString("4a2b6c8d-1e3f-4a5b-8c7d-9e0f1a2b3c4d");
            }

            @Override
            public String getPlayerName()
            {
                return "Someone";
            }

            @Override
            public boolean setUpdateListener(Consumer<IPlayerProfile> listener)
            {
                return true;
            }

        };
    }

    private static final class CountingProvider implements ISkinProvider
    {

        int calls;

        @Override
        public ISkin getSkin(IPlayerProfile profile)
        {
            calls++;
            SkinData skin = new SkinData("counting");
            skin.put(new byte[] { 1 }, "default");
            return skin;
        }

    }

    private static final class StoreProvider implements ISkinProvider
    {

        private final CustomServerSettingsStore store;
        int calls;

        StoreProvider(CustomServerSettingsStore store)
        {
            this.store = store;
        }

        @Override
        public ISkin getSkin(IPlayerProfile profile)
        {
            calls++;
            SkinData skin = new SkinData(store.getEffective().getSkinHost());
            skin.put(new byte[] { 1 }, "default");
            return skin;
        }

    }

    @Test
    public void invalidateCacheRebuildsBundlesFromProviders()
    {
        ISkinProviderService service = SkinProviderAPI.create();
        CountingProvider provider = new CountingProvider();
        service.registerProvider(provider);
        IPlayerProfile profile = profile();

        ISkin first = service.getSkin(profile);
        assertSame(first, service.getSkin(profile));
        assertEquals(1, provider.calls);

        service.invalidateCache();
        ISkin second = service.getSkin(profile);
        assertNotSame(first, second);
        assertEquals(2, provider.calls);
    }

    @Test
    public void aServerOverrideReachesNewBundlesAfterInvalidation()
    {
        CustomServerSettingsStore store = new CustomServerSettingsStore();
        store.setClient(new CustomServerSettings(true, "client-host", ""));
        ISkinProviderService service = SkinProviderAPI.create();
        StoreProvider provider = new StoreProvider(store);
        service.registerProvider(provider);
        IPlayerProfile profile = profile();

        ISkin first = ((SkinBundle) service.getSkin(profile)).resolve();
        assertEquals("client-host", ((SkinData) first).getOrigin());

        store.setServer(new CustomServerSettings(true, "server-host", ""));
        service.invalidateCache();

        ISkin second = ((SkinBundle) service.getSkin(profile)).resolve();
        assertEquals("server-host", ((SkinData) second).getOrigin());
        assertEquals(2, provider.calls);
    }

}
