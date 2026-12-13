package lain.mods.skins.providers;

import java.util.Objects;

public final class CustomServerSettings
{

    public static final CustomServerSettings DISABLED = new CustomServerSettings(false, "", "");

    private final boolean enabled;
    private final String skinHost;
    private final String capeHost;

    public CustomServerSettings(boolean enabled, String skinHost, String capeHost)
    {
        this.enabled = enabled;
        this.skinHost = skinHost == null ? "" : skinHost;
        this.capeHost = capeHost == null ? "" : capeHost;
    }

    public static CustomServerSettings resolve(CustomServerSettings server, CustomServerSettings client)
    {
        if (server != null && server.enabled)
            return server;
        return client != null ? client : DISABLED;
    }

    public boolean isEnabled()
    {
        return enabled;
    }

    public String getSkinHost()
    {
        return skinHost;
    }

    public String getCapeHost()
    {
        return capeHost;
    }

    @Override
    public boolean equals(Object other)
    {
        if (this == other)
            return true;
        if (!(other instanceof CustomServerSettings))
            return false;
        CustomServerSettings that = (CustomServerSettings) other;
        return enabled == that.enabled && skinHost.equals(that.skinHost) && capeHost.equals(that.capeHost);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(enabled, skinHost, capeHost);
    }

    @Override
    public String toString()
    {
        return "CustomServerSettings[enabled=" + enabled + ", skinHost=" + skinHost + ", capeHost=" + capeHost + "]";
    }

}
