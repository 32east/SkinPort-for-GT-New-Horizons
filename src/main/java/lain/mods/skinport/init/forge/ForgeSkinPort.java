package lain.mods.skinport.init.forge;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.UUID;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import lain.mods.skinport.impl.forge.ExtrudedSkinLayers;
import lain.mods.skinport.impl.forge.SkinCustomization;
import lain.mods.skinport.impl.forge.network.NetworkManager;
import lain.mods.skinport.impl.forge.network.packet.PacketGet0;
import lain.mods.skinport.impl.forge.network.packet.PacketGet1;
import lain.mods.skinport.impl.forge.network.packet.PacketPut0;
import lain.mods.skinport.impl.forge.network.packet.PacketPut1;
import lain.mods.skinport.impl.forge.network.packet.PacketPut2;
import lain.mods.skins.api.SkinProviderAPI;
import lain.mods.skins.api.interfaces.IPlayerProfile;
import lain.mods.skins.api.interfaces.ISkin;
import lain.mods.skins.api.interfaces.ISkinProvider;
import lain.mods.skins.impl.LegacyConversion;
import lain.mods.skins.impl.PlayerProfile;
import lain.mods.skins.impl.SkinData;
import lain.mods.skins.impl.SkinLog;
import lain.mods.skins.providers.CrafatarCapeProvider;
import lain.mods.skins.providers.CrafatarSkinProvider;
import lain.mods.skins.providers.CustomServerSettings;
import lain.mods.skins.providers.CustomServerSettingsStore;
import lain.mods.skins.providers.CustomServerCapeProvider;
import lain.mods.skins.providers.CustomServerCapeProvider2;
import lain.mods.skins.providers.CustomServerSkinProvider;
import lain.mods.skins.providers.CustomServerSkinProvider2;
import lain.mods.skins.providers.MojangCapeProvider;
import lain.mods.skins.providers.MojangSkinProvider;
import lain.mods.skins.providers.UserManagedCapeProvider;
import lain.mods.skins.providers.UserManagedSkinProvider;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

@Mod(modid = "skinport", useMetadata = true, acceptableRemoteVersions = "*")
public class ForgeSkinPort
{

    private static class DefaultSkinProvider implements ISkinProvider
    {

        ISkin DefaultSteve;
        ISkin DefaultAlex;

        DefaultSkinProvider()
        {
            try
            {
                byte[] data;
                ((SkinData) (DefaultSteve = new SkinData("default-steve"))).put(data = IOUtils.toByteArray(DefaultSkinProvider.class.getResource("/DefaultSteve.png")), SkinData.judgeSkinType(data));
                ((SkinData) DefaultSteve).asFallback();
                ((SkinData) (DefaultAlex = new SkinData("default-alex"))).put(data = IOUtils.toByteArray(DefaultSkinProvider.class.getResource("/DefaultAlex.png")), SkinData.judgeSkinType(data));
                ((SkinData) DefaultAlex).asFallback();
            }
            catch (IOException e)
            {
                DefaultSteve = null;
                DefaultAlex = null;
            }
        }

        @Override
        public ISkin getSkin(IPlayerProfile profile)
        {
            // Decided by the id the player was first seen with, as 1.8 does with the entity's id.
            // The current id changes when an offline profile is resolved, and a bundle rebuilt
            // after that would switch the stand-in from Steve to Alex halfway through the join.
            UUID uuid = profile instanceof PlayerProfile ? ((PlayerProfile) profile).getOriginalID() : profile.getPlayerID();
            if (uuid != null && (uuid.hashCode() & 0x1) == 1)
                return DefaultAlex;
            return DefaultSteve;
        }

    }

    @SidedProxy(clientSide = "lain.mods.skinport.init.forge.ClientProxy", serverSide = "lain.mods.skinport.init.forge.CommonProxy")
    public static CommonProxy proxy = new CommonProxy();
    public static NetworkManager network = new NetworkManager("skinport");
    public static final CustomServerSettingsStore customServerSettings = new CustomServerSettingsStore();
    public static volatile CustomServerSettings serverCustomServerSettings = CustomServerSettings.DISABLED;

    private static CustomServerSkinProvider2 customServerSkinProvider;
    private static CustomServerCapeProvider2 customServerCapeProvider;

    public static volatile boolean extrudedLayers;
    private static Boolean extrudedLayersSaved;

    public static void loadOptions()
    {
        try
        {
            for (String line : FileUtils.readLines(Paths.get(".", "options_skinport.txt").toFile(), StandardCharsets.UTF_8))
            {
                String[] as = line.split(":", 2);
                if (as.length != 2 || as[0].startsWith("#"))
                    continue;
                if ("clientFlags".equals(as[0]))
                    SkinCustomization.ClientFlags = Integer.parseInt(as[1]);
                if ("extrudedLayers".equals(as[0]))
                {
                    extrudedLayersSaved = Integer.parseInt(as[1]) != 0;
                    extrudedLayers = extrudedLayersSaved;
                }
            }
        }
        catch (FileNotFoundException | NumberFormatException e)
        {
            saveOptions();
        }
        catch (IOException e)
        {
            System.err.println(String.format("Error loading options: %s", e.getMessage()));
        }
    }

    public static void saveOptions()
    {
        try
        {
            String content = String.format("clientFlags:%d", SkinCustomization.ClientFlags);
            if (extrudedLayersSaved != null)
                content += String.format("%nextrudedLayers:%d", extrudedLayersSaved ? 1 : 0);
            FileUtils.write(Paths.get(".", "options_skinport.txt").toFile(), content, StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            System.err.println(String.format("Error saving options: %s", e.getMessage()));
        }
    }

    public static void toggleExtrudedLayers()
    {
        extrudedLayers = !extrudedLayers;
        extrudedLayersSaved = extrudedLayers;
        ExtrudedSkinLayers.setEnabled(extrudedLayers);
        saveOptions();
        SkinLog.debug("extruded layers toggled in the GUI: %s", extrudedLayers);
    }

    public static void applyClientCustomServerSettings(CustomServerSettings settings)
    {
        customServerSettings.setClient(settings);
        refreshCustomServerProviders();
    }

    public static void applyServerCustomServerSettings(CustomServerSettings settings)
    {
        if (customServerSettings.setServer(settings))
            refreshCustomServerProviders();
    }

    public static void clearServerCustomServerSettings()
    {
        if (customServerSettings.clearServer())
            refreshCustomServerProviders();
    }

    private static CustomServerSettings readServerCustomServerSettings(Configuration config)
    {
        boolean useCustomServer = config.getBoolean("useCustomServer", "server", false, "when true, joining clients use hostCustomServerSkin and hostCustomServerCape instead of their own client settings");
        String hostCustomServerSkin = config.getString("hostCustomServerSkin", "server", "", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
        String hostCustomServerCape = config.getString("hostCustomServerCape", "server", "", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
        return new CustomServerSettings(useCustomServer, hostCustomServerSkin, hostCustomServerCape);
    }

    private static void refreshCustomServerProviders()
    {
        CustomServerSettings effective = customServerSettings.getEffective();
        if (customServerSkinProvider != null)
            customServerSkinProvider.setHost(effective.isEnabled() ? effective.getSkinHost() : "");
        if (customServerCapeProvider != null)
            customServerCapeProvider.setHost(effective.isEnabled() ? effective.getCapeHost() : "");
        SkinProviderAPI.SKIN.invalidateCache();
        SkinProviderAPI.CAPE.invalidateCache();
        SkinLog.debug("customServer: source=%s enabled=%s skinHost=%s capeHost=%s", customServerSettings.hasServerOverride() ? "server" : "client", effective.isEnabled(), effective.getSkinHost(), effective.getCapeHost());
    }

    @Mod.EventHandler
    public void init(FMLPreInitializationEvent event)
    {
        if (event.getSide().isClient())
        {
            proxy.verifyCompatibility();
            loadOptions();

            Configuration config = new Configuration(event.getSuggestedConfigurationFile());
            SkinLog.setEnabled(config.getBoolean("debugLogging", "client", false, "log the skin pipeline (provider results, model/texture resolution, bundle reloads) to the game log"));
            boolean useMojang = config.getBoolean("useMojang", "client", true, "");
            boolean useCrafatar = config.getBoolean("useCrafatar", "client", true, "");
            boolean useCustomServer = config.getBoolean("useCustomServer", "client", false, "");
            String hostCustomServer = config.getString("hostCustomServer", "client", "http://example.com", "/skins/(uuid|username) and /capes/(uuid|username) will be queried for respective resources");
            boolean useCustomServerTemplate = config.getBoolean("useCustomServer2", "client", false, "");
            String hostCustomServerTemplateSkin = config.getString("hostCustomServer2Skin", "client", "http://example.com/skins/%auto%", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
            String hostCustomServerTemplateCape = config.getString("hostCustomServer2Cape", "client", "http://example.com/capes/%auto%", "%name% will be replaced by username, %uuid% will be replaced by uuid, %auto% will be replaced by username or uuid accordingly");
            boolean configuredExtrudedLayers = config.getBoolean("extrudedLayers", "client", false, "render outer skin layers as solid shells on the base skin instead of floating boxes");
            float extrudedLayerThickness = config.getFloat("extrudedLayerThickness", "client", ExtrudedSkinLayers.DEFAULT_THICKNESS, 0.05F, 1.0F, "thickness of an extruded layer in model pixels");
            float extrudedLayerDistance = config.getFloat("extrudedLayerDistance", "client", 12.0F, 1.0F, 64.0F, "maximum distance in blocks at which layers are extruded; farther players use flat boxes");
            boolean extrudedHat = config.getBoolean("extrudedHat", "client", true, "extrude the hat layer");
            boolean extrudedJacket = config.getBoolean("extrudedJacket", "client", true, "extrude the jacket layer");
            boolean extrudedLeftSleeve = config.getBoolean("extrudedLeftSleeve", "client", true, "extrude the left sleeve layer");
            boolean extrudedRightSleeve = config.getBoolean("extrudedRightSleeve", "client", true, "extrude the right sleeve layer");
            boolean extrudedLeftTrouser = config.getBoolean("extrudedLeftTrouser", "client", true, "extrude the left trouser layer");
            boolean extrudedRightTrouser = config.getBoolean("extrudedRightTrouser", "client", true, "extrude the right trouser layer");
            serverCustomServerSettings = readServerCustomServerSettings(config);
            if (config.hasChanged())
                config.save();

            if (extrudedLayersSaved == null)
                extrudedLayers = configuredExtrudedLayers;
            ExtrudedSkinLayers.configure(extrudedLayers, extrudedLayerThickness, extrudedLayerDistance, extrudedHat, extrudedJacket, extrudedLeftSleeve, extrudedRightSleeve, extrudedLeftTrouser, extrudedRightTrouser);
            customServerSettings.setClient(new CustomServerSettings(useCustomServerTemplate, hostCustomServerTemplateSkin, hostCustomServerTemplateCape));

            SkinProviderAPI.SKIN.clearProviders();
            SkinProviderAPI.SKIN.registerProvider(new UserManagedSkinProvider(Paths.get(".", "cachedImages")).withFilter(LegacyConversion.createFilter()));
            if (useCustomServer)
                SkinProviderAPI.SKIN.registerProvider(new CustomServerSkinProvider().setHost(hostCustomServer).withFilter(LegacyConversion.createFilter()));
            customServerSkinProvider = new CustomServerSkinProvider2().withFilter(LegacyConversion.createFilter());
            SkinProviderAPI.SKIN.registerProvider(customServerSkinProvider);
            if (useMojang)
                SkinProviderAPI.SKIN.registerProvider(new MojangSkinProvider().withFilter(LegacyConversion.createFilter()));
            if (useCrafatar)
                SkinProviderAPI.SKIN.registerProvider(new CrafatarSkinProvider().withFilter(LegacyConversion.createFilter()));
            SkinProviderAPI.SKIN.registerProvider(new DefaultSkinProvider());

            SkinProviderAPI.CAPE.clearProviders();
            SkinProviderAPI.CAPE.registerProvider(new UserManagedCapeProvider(Paths.get(".", "cachedImages")));
            if (useCustomServer)
                SkinProviderAPI.CAPE.registerProvider(new CustomServerCapeProvider().setHost(hostCustomServer));
            customServerCapeProvider = new CustomServerCapeProvider2();
            SkinProviderAPI.CAPE.registerProvider(customServerCapeProvider);
            if (useMojang)
                SkinProviderAPI.CAPE.registerProvider(new MojangCapeProvider());
            if (useCrafatar)
                SkinProviderAPI.CAPE.registerProvider(new CrafatarCapeProvider());

            refreshCustomServerProviders();
            SkinLog.debug("providers: userManaged=on mojang=%s crafatar=%s customServer=%s customServerSettings=%s", useMojang, useCrafatar, useCustomServer, useCustomServerTemplate);
            // Loading the rest of the game takes long enough for the own skin to arrive meanwhile
            proxy.keepOwnSkinWarm();
        }
        else
        {
            Configuration config = new Configuration(event.getSuggestedConfigurationFile());
            serverCustomServerSettings = readServerCustomServerSettings(config);
            if (config.hasChanged())
                config.save();
        }

        network.registerPacket(1, PacketGet0.class);
        network.registerPacket(2, PacketPut0.class);
        network.registerPacket(3, PacketGet1.class);
        network.registerPacket(4, PacketPut1.class);
        network.registerPacket(5, PacketPut2.class);

        MinecraftForge.EVENT_BUS.register(proxy);
        FMLCommonHandler.instance().bus().register(proxy);
        proxy.registerReloadListener();
        proxy.registerAutoTest();
        proxy.registerKeyBinds();
    }

}
