# Quest Companion

[![Build](https://github.com/slopmonium/quest-companion/actions/workflows/build.yml/badge.svg)](https://github.com/slopmonium/quest-companion/actions/workflows/build.yml)

A client-only Forge 1.20.1 mod for the **Star Technology** modpack that shows your **FTB Quests** book and
**EMI** recipes in a browser, so you can keep them open on a second monitor.

![Quest map with the Steel quest selected](docs/screenshots/quest-map.png)

## Features

**Quest book on a second screen.** Chapters, a zoomable and draggable quest map, live progress (refreshed every
few seconds), and the full quest description with tasks, rewards and prerequisites. Hidden quests stay hidden,
exactly as in your in-game book.

**Drill into recipes.** Click any task item, reward, recipe slot or machine icon to see its recipes and uses,
drawn by EMI itself (GregTech's EU/t, duration and temperature included). Keep clicking ingredients to go deeper;
the breadcrumb bar takes you back.

![Recipes for Steel Ingot, hovering the Oxygen input](docs/screenshots/recipes.png)

Slots that accept several items (tags) let you pick one:

![Choosing between accepted items for a slot](docs/screenshots/ingredient-choice.png)

**Push recipes into the game.** With a crafting table, pattern terminal or similar open in the game, press
**Fill** to move the ingredients in. This is the same thing EMI's `+` button does. Shift-click fills as many as
possible. The button stays greyed out unless the open screen accepts that recipe and you have the items.

![Fill button on a crafting recipe](docs/screenshots/fill.png)

**Search any item** from the top bar.

![Item search](docs/screenshots/search.png)

> The screenshots come from the built-in preview server (`./gradlew previewServer`), which runs this mod's real
> web UI and web server against a small sample quest book. Item icons are GregTech CEu Modern textures. In game,
> the recipe pictures are rendered live by EMI.

## Install

1. Download `questcompanion-<version>.jar` from [Releases](https://github.com/slopmonium/quest-companion/releases)
   and put it in your instance's `mods/` folder. Servers don't need it, and clients with it can join servers
   that don't have it.
2. Start the game. The log says `Quest Companion is serving on http://127.0.0.1:8765/`.
3. Open that address in a browser on your second monitor. Alternatively, type `/questcompanion` in chat for a
   clickable link, or bind *Open companion page in browser* under Controls → Quest Companion.

Config: `config/questcompanion-client.toml` (`enabled`, `port`).

### Flatpak (Prism Launcher etc.)

It works as-is. Flatpak launchers share the host network, so `127.0.0.1:8765` inside the sandbox is the address
your browser uses too, whether the browser is a Flatpak or not. The keybind opens your browser through the
Flatpak portal. If the page won't load, check that the launcher still has the **Network** permission
(Flatseal → the launcher → *Network*). Without it, the sandbox gets its own isolated localhost.

## Who can reach it

The server is meant for browsers on your own computer, and only for the companion page itself:

| Request from | Result |
|---|---|
| Another computer on your network or the internet | Refused: the server listens on `127.0.0.1` only and also rejects any non-loopback connection. |
| A browser on your computer, opening `http://127.0.0.1:8765/` or `http://localhost:8765/` | Allowed. |
| Another website open in that browser (embedding an image, `fetch`, a hidden form) | Refused: `Sec-Fetch-Site`/`Origin` must be the companion page itself; responses carry `Cross-Origin-Resource-Policy: same-origin`, `X-Frame-Options: DENY` and no CORS headers. |
| A web page using a DNS-rebinding trick | Refused: the `Host` header must be `localhost` or `127.0.0.1`. |
| Fill (`POST /api/fill/…`) | Needs everything above plus a same-origin `Origin` and the custom `X-Quest-Companion` header, which other sites can't send. |

The rules live in [`AccessPolicy`](src/main/java/net/slopmonium/questcompanion/core/web/AccessPolicy.java) and are
covered by `AccessPolicyTest` and `WebServerTest`. One limitation applies to any localhost server: a *program*
already running on your computer could pretend to be a browser. That's outside what a web server can prevent.

## Build from source

Needs JDK 17. Gradle downloads Forge and the pinned mod jars.

```bash
./gradlew build            # jar in build/libs/, runs unit tests
./gradlew previewServer    # UI with sample data at http://127.0.0.1:8765/ — no Minecraft needed
```

The FTB Quests / FTB Library / FTB Teams / Architectury / EMI versions in `gradle.properties` are pinned to the exact
CurseForge files shipped in *Star Technology 1.20.1 THETA 2 HOTFIX 4*. When the pack updates, copy the new file IDs
from the pack's `manifest.json`.

To regenerate the preview images: `python3 tools/preview/make_assets.py <GregTech-Modern checkout>`.

## Releasing

Push a version tag. The [Release workflow](.github/workflows/release.yml) builds and tests the jar with that
version and attaches it to a GitHub release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Every push and pull request also runs the [Build workflow](.github/workflows/build.yml).

## How it's put together

One responsibility per class; dependencies point inward toward small interfaces.

```
net.slopmonium.questcompanion
├── core/                    no Minecraft code; unit tested
│   ├── domain/              immutable records the page receives (QuestNode, RecipeCard, FillCheck …)
│   ├── port/                QuestBookSource · RecipeSource · RecipeFiller · ImageSource
│   ├── concurrent/          TaskRunner + ThreadConfinement (runs any port on the game thread)
│   ├── json/JsonWriter      dependency-free record → JSON
│   └── web/                 JDK HttpServer, AccessPolicy, endpoints as pure Request → Response functions
├── client/                  Minecraft glue that belongs to neither mod
│   ├── render/              Painting, OffscreenPainter (framebuffer → PNG), PngCache
│   ├── session/             HandleRegistry (opaque ids for game objects), reset on logout
│   ├── stack/StackCatalog   lets quests link items to recipes without knowing about EMI
│   ├── ui/                  keybind, /questcompanion command
│   └── ClientBootstrap      composition root: the only class that knows concrete types
└── integration/
    ├── ftbquests/           QuestBookSource + quest icons; depends only on StackCatalog
    └── emi/                 RecipeSource, RecipeFiller, StackCatalog + stack/recipe pictures
```

The FTB Quests and EMI integrations never reference each other; `ClientBootstrap` connects them through
`StackCatalog`. The web layer only knows the four ports. Adapters can assume they're on the game thread because
`ThreadConfinement` wraps each port in a proxy that hops threads.

**One thing that may need updating:** Fill uses `dev.emi.emi.registry.EmiRecipeFiller`, which is public but not part
of EMI's official API. It is used only in `EmiRecipeFill`. If a future EMI release changes it, the Fill button
switches itself off (logged once) and the rest keeps working.

## License

MIT, see [LICENSE](LICENSE). Preview images are derived from GregTech CEu Modern textures (LGPL-3.0); see
[`src/test/resources/preview/ATTRIBUTION.md`](src/test/resources/preview/ATTRIBUTION.md).
