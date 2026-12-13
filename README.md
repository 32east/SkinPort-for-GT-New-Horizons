# SkinPort for GT New Horizons

SkinPort brings the Minecraft 1.8 skin format to Forge-based Minecraft 1.7.10. This fork is maintained primarily for the **GT New Horizons** modpack and its client stack, while remaining usable in other Forge 1.7.10 installations where compatible.
It may also be used outside of GT New Horizons, but compatibility with other modpacks or custom setups is not guaranteed.

## GT New Horizons 2.9.2

Install the SkinPort JAR in the client mod list. On GTNH's lwjgl3ify / RetroFuturaBootstrap
launcher, SkinPort skips the bundled SimpleSkinBackport before Forge loads its player-rendering
patches. The SimpleSkinBackport JAR stays in place and loads again if you remove SkinPort.
On legacy LaunchWrapper, disable SimpleSkinBackport manually if both mods are present.
SkinPort works with a server that is running without SkinPort.

For a local skin override on an offline-mode server, put a PNG named exactly like the
player's nickname in the instance's `cachedImages/skins/` folder. SkinPort also checks the
configured skin providers, including the custom server providers.
