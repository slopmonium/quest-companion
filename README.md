# Quest Companion

[![Build](https://github.com/slopmonium/quest-companion/actions/workflows/build.yml/badge.svg)](https://github.com/slopmonium/quest-companion/actions/workflows/build.yml)

A client-only Forge 1.20.1 mod for the **Star Technology** modpack that shows your **FTB Quests** book and
**EMI** recipes in a browser, so you can keep them open on a second monitor.

![Quest map with the Steel quest selected](docs/screenshots/quest-map.png)

## Features

**Quest book on a second screen.** Chapters, a zoomable and draggable quest map, and the full quest description
with tasks, rewards and prerequisites. Hidden quests stay hidden, exactly as in your in-game book. Text keeps its
Minecraft formatting: colours, bold/italic, `§` codes, item rarity colours, even `§k` "magic" text.

**Drill into recipes.** Click any task item, reward, recipe slot, ingredient or machine to see its recipes and
uses. The pictures are drawn by EMI itself, so GregTech's EU/t, duration and temperature are included, and so
are LDLib-drawn pages like *Multiblock Info*. Keep clicking ingredients to go deeper; the breadcrumb bar takes you
back. Filter by category, zoom recipes from 100% to 400%, or press **Focus** to hide the map and give recipes the
whole screen.

**See what you have, like EMI does from a crafting screen.** Hover a recipe's **Fill** button (even a greyed-out
one) and every input is marked:

- green: you have it (inventory, plus the open terminal's storage)
- blue: the open AE2 network will auto-craft it
- red: missing

The same colours tint the slots in the recipe picture. They stay hidden otherwise, so recipes are easy to read.

![Hovering Fill on a crafting recipe shows two nuggets will be auto-crafted](docs/screenshots/recipes.png)

![Focus mode, filtered to the Macerator category](docs/screenshots/recipes-focus.png)

**Push recipes into the game.** With a crafting table or terminal open in the game, press **Fill** to move the
ingredients in. This is the same as EMI's `+` button. Shift-click fills as many as possible. The button only
lights up when the open screen can take that recipe.

| Open in game | What Fill does |
|---|---|
| Crafting table, inventory crafting grid | Fills crafting recipes (EMI) |
| AE2 *Crafting Terminal*, *Wireless Crafting Terminal* | Fills crafting recipes from the ME network (AE2's EMI handler) |
| AE2 *Pattern Encoding Terminal* | Encodes **any** recipe, GregTech machines included, as a pattern |
| AE2 Wireless Terminals: wireless crafting / pattern / universal | Same as the AE2 terminals above (AE2WT's EMI handler) |
| Tom's Simple Storage *Crafting Terminal* (block or wireless) | Fills crafting recipes from the storage (Tom's EMI handler) |
| Anything with JEI recipe-transfer support | Through EMI's JEI bridge, for categories that come from JEI |

**Live.** The page updates the moment the open screen or your storage changes, over a websocket. If that isn't
available, it falls back to refreshing every few seconds. Quest progress refreshes every few seconds.

**Search any item** from the top bar.

![Item search](docs/screenshots/search.png)

> The screenshots come from the built-in preview server (`./gradlew previewServer`). It runs this mod's real web
> UI, web server and websocket against a small sample quest book that pretends an AE2 crafting terminal is open.
> Item icons are GregTech CEu Modern textures. In game, the recipe pictures are rendered live by EMI.

## Install

1. Download `questcompanion-<version>.jar` from [Releases](https://github.com/slopmonium/quest-companion/releases)
   and put it in your instance's `mods/` folder. Servers don't need it, and clients with it can join servers
   that don't have it.
2. Start the game. The log says `Quest Companion is serving on http://127.0.0.1:8765/`.
3. Open the page with the **Quest Companion button in your inventory**, in the FTB sidebar right after the
   quest book (a small monitor with a green check). Alternatively, open `http://127.0.0.1:8765/` in a browser,
   type `/questcompanion` in chat for a clickable link, or bind *Open companion page in browser* under
   Controls → Quest Companion. You can hide the button like any FTB sidebar button.

Config: `config/questcompanion-client.toml`: `enabled`, `port` (page, default 8765), and `livePort` (websocket, default 8766; `0` turns live updates off).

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
| The live-updates websocket (`ws://127.0.0.1:8766/live`) | Only from this computer, and only when the browser's `Origin` is the companion page (`http://127.0.0.1:8765` or `http://localhost:8765`). Browsers always send it on websocket handshakes. |
| Fill (`POST /api/fill/…`) | Needs everything above plus a same-origin `Origin` and the custom `X-Quest-Companion` header, which other sites can't send. |

The rules live in [`AccessPolicy`](src/main/java/net/slopmonium/questcompanion/core/web/AccessPolicy.java) and are
covered by `AccessPolicyTest`, `WebServerTest`, `LiveSocketPolicyTest` and `LiveUpdateServerTest`. One limitation applies to any localhost server: a *program*
already running on your computer could pretend to be a browser. That's outside what a web server can prevent.

## Long sessions

Everything the mod remembers between requests has a ceiling, so leaving the game and the page open for hours
does not make memory grow:

- Ids handed to the page for stacks, recipes and categories are kept in size-capped LRU maps. They're cleared
  when you leave a world, and recipe ids are also dropped when EMI reloads recipes (`/reload`, F3+T).
- Rendered pictures live in a 64 MB LRU cache, cleared the same way.
- Each live-updates connection buffers at most one pending message per kind, so a frozen or suspended browser
  tab can't build up a backlog. Connections, handshakes and HTTP request queues are capped, and connections that
  stop answering pings are closed.
- Requests that time out waiting for the game are cancelled, not run late, and capture buffers are freed right away.
- A failure that repeats on every poll is logged a few times, then about once a minute with a count.

These limits are covered by unit tests (`HandleRegistryTest`, `LogThrottleTest`, `CoalescingOutboxTest`,
`LiveUpdateServerLoadTest`). A local soak run of the web and websocket servers handled 21k requests, 103k
events and 5.4k websocket connect/disconnects, with heap flat and no leftover threads.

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
│   ├── live/                RFC 6455 websocket server pushing LiveEvents (origin-locked, coalescing outboxes)
│   ├── session/             HandleRegistry (bounded LRU ids for game objects), SessionScoped
│   ├── util/LogThrottle     keeps repeating failures from flooding the log
│   ├── json/JsonWriter      dependency-free record → JSON
│   └── web/                 JDK HttpServer, AccessPolicy, endpoints as pure Request → Response functions
├── client/                  Minecraft glue that belongs to neither mod
│   ├── render/              Painting, OffscreenPainter, WindowSpacePainter (recipes/LDLib), PngCache
│   ├── text/RichTexts       Minecraft Component → RichText (same parser as the game's font)
│   ├── live/                watchers that publish crafting/world changes
│   ├── stack/               StackCatalog (quests → recipes), AutocraftLookup (storage → "will be crafted")
│   ├── ui/                  CompanionOpener, keybind, /questcompanion command
│   └── ClientBootstrap      composition root: the only class that knows concrete types
└── integration/
    ├── ftbquests/           QuestBookSource + quest icons; depends only on StackCatalog
    ├── ftblibrary/          inventory sidebar button (FTB Library CustomClickEvent)
    ├── emi/                 RecipeSource, RecipeFiller, StackCatalog, availability, crafting-state probe, reload watcher
    └── ae2/                 optional: AutocraftLookup from the open terminal (loaded only with AE2)
```

The FTB Quests and EMI integrations never reference each other; `ClientBootstrap` connects them through
`StackCatalog`. The web layer only knows the four ports. Adapters can assume they're on the game thread because
`ThreadConfinement` wraps each port in a proxy that hops threads.

**One thing that may need updating:** Fill and live crafting updates use `dev.emi.emi.registry.EmiRecipeFiller`,
which is public but not part of EMI's official API. It is used only in `EmiInternals`. If a future EMI release
changes it, those two features switch themselves off (logged once) and the rest keeps working.

## License

MIT, see [LICENSE](LICENSE). Preview images are derived from GregTech CEu Modern textures (LGPL-3.0); see
[`src/test/resources/preview/ATTRIBUTION.md`](src/test/resources/preview/ATTRIBUTION.md).
