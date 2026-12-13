package lain.mods.skins.providers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lain.mods.skins.api.interfaces.IPlayerProfile;
import lain.mods.skins.api.interfaces.ISkin;
import org.junit.Test;

public class CustomServerSkinProvider2Test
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

    private static void awaitSettled(ISkin skin) throws Exception
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (!skin.isSettled() && System.nanoTime() < deadline)
            Thread.sleep(5);
    }

    @Test
    public void emptyHostSettlesWithoutASkin() throws Exception
    {
        CustomServerSkinProvider2 provider = new CustomServerSkinProvider2();
        ISkin skin = provider.getSkin(profile());
        awaitSettled(skin);
        assertTrue(skin.isSettled());
        assertFalse(skin.isDataReady());
    }

    @Test
    public void hostWithoutPlaceholdersSettlesWithoutASkin() throws Exception
    {
        CustomServerSkinProvider2 provider = new CustomServerSkinProvider2().setHost("http://example.com/skins/static.png");
        ISkin skin = provider.getSkin(profile());
        awaitSettled(skin);
        assertTrue(skin.isSettled());
        assertFalse(skin.isDataReady());
    }

    @Test
    public void clearedHostSettlesWithoutASkin() throws Exception
    {
        CustomServerSkinProvider2 provider = new CustomServerSkinProvider2().setHost("http://example.com/skins/%name%.png");
        provider.setHost("");
        ISkin skin = provider.getSkin(profile());
        awaitSettled(skin);
        assertTrue(skin.isSettled());
        assertFalse(skin.isDataReady());
    }

    @Test
    public void capeProviderWithEmptyHostSettlesWithoutASkin() throws Exception
    {
        CustomServerCapeProvider2 provider = new CustomServerCapeProvider2();
        ISkin skin = provider.getSkin(profile());
        awaitSettled(skin);
        assertTrue(skin.isSettled());
        assertFalse(skin.isDataReady());
    }

}
