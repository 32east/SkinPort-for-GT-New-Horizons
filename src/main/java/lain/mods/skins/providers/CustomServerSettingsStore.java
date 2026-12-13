package lain.mods.skins.providers;

public final class CustomServerSettingsStore
{

    private CustomServerSettings client = CustomServerSettings.DISABLED;
    private CustomServerSettings server;

    public synchronized CustomServerSettings getClient()
    {
        return client;
    }

    public synchronized CustomServerSettings getServer()
    {
        return server;
    }

    public synchronized void setClient(CustomServerSettings settings)
    {
        client = settings != null ? settings : CustomServerSettings.DISABLED;
    }

    public synchronized boolean setServer(CustomServerSettings settings)
    {
        CustomServerSettings before = getEffective();
        server = settings;
        return !before.equals(getEffective());
    }

    public synchronized boolean clearServer()
    {
        return setServer(null);
    }

    public synchronized CustomServerSettings getEffective()
    {
        return CustomServerSettings.resolve(server, client);
    }

    public synchronized boolean hasServerOverride()
    {
        return server != null && server.isEnabled();
    }

}
