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

A dedicated server running SkinPort can impose its CustomServer2 providers on joining
clients. In the server's `config/skinport.cfg`, set `useCustomServer=true` in the
`server` category together with `hostCustomServerSkin` and `hostCustomServerCape`
(the same `%name%`/`%uuid%`/`%auto%` templates as on the client), then restart the server.
The server sends these
to the client on login, and they replace the client's own CustomServer2 settings for
that connection. When the server does not enable it, the client's settings apply
unchanged; disconnecting restores them as well. Servers without SkinPort never override
the client.

Outer skin layers can be drawn either as solid shells sitting on the base skin or as the
classic floating boxes. The choice is made with the "Solid layers" button on the skin
customisation screen (saved per client), and defaults to the `extrudedLayers` client
setting in `config/skinport.cfg`, which defaults to the classic floating boxes.
Thickness, render distance and which parts are solid are configured there as well.
In packs whose options screen replaces the vanilla one, the same screen opens with the
SkinPort key binding (bind it under Controls).
