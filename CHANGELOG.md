# Remnants Minimap v2.4.0

**Supported MC Versions:** 26.3, 26.2, 1.21.1 (NeoForge/Fabric), 1.20.1 (Forge/Fabric)

## Fixed

- **Guests keep their map and markers in worlds a friend hosts.** The map was kept under the address you
  joined, and a world opened to LAN or through a tunnel gets a new one each time, so everyone but the host
  started over. It now goes by an id saved with the world. **The host needs this version too.** Maps you
  already have for a server are kept.
- **`/remnantmap recover`** brings back the markers and explored land that older versions left behind for the
  same host. It asks first, and never replaces what you have. See `docs/multiplayer.md`.

## New

- **Share markers in chat.** Right-click a marker, **Share in chat**, then send it to everyone or as a private
  message. Players with the mod click **[Add to map]**; everyone else can read the coordinates. Nothing is
  needed on the server. To hide the offers: Settings, Markers, **Shared Markers**.
- **Land claims on both maps**, from Open Parties and Claims: tinted in the claim's color, with the owner's
  name under the cursor on the world map. Turn it off with **Land Claims** in the Minimap and World Map
  settings. Other claims mods can add theirs through the new `MapClaims` API. See `docs/claims.md`.
- **Maps that need an item, for modpacks.** Off by default. With `mapItem.required` in
  `config/remnantminimaps-server.json`, the maps only work while the player carries a map (or any items you
  list) in the inventory or in a Curios, Trinkets or Accessories slot.

### Upgrade Notes

1. No config reset required. Update the host or server and the players together to get the lasting maps.
2. On servers without the mod the map now appears about two seconds after joining.

---

# Remnants Minimap v2.3.0

## New

- **Icon size per marker group.** Settings, Markers now has an **Icon Size** row for each of the nine marker
  groups (Graces, Beacons, Bloodstains, Rest & Home, Settlements, Dungeons, Threats, Resources, Landmarks),
  from 50% to 250%, on top of the global Icon Size. It applies on the world map and the minimap, and on the
  world map the hover and click area follows the drawn size. Config: `markerGroupScale` (group key to
  multiplier, every group `1.0` by default). See `docs/marker-sizes.md`.
- **Hide the cursor coordinates on the world map.** Settings, Minimap, **World Map Coordinates** (next to
  **Coordinates**). Config: `worldMapCoordinates`, default `true` (shown). This replaces the
  `map.showCoordinates` option of the old Odyssey Map 1.x, which the current settings file does not have.

### Upgrade Notes

1. No config reset required; older config files keep the current look (coordinates shown, every group at
   100%).

---

# Remnants Minimap v2.2.1

## Fixed

- **Less client lag with resource-pack colormaps.** The minimap now remembers the grass and leaf color of each
  map column, and only asks the game again when that column changes. Mods and packs that make block colors
  costly (for example Polytone's custom colormaps) no longer slow the client tick while the map refreshes the
  area around you.

---

# Remnants Minimap v2.2.0

**Supported MC Versions:** 26.3, 26.2, 1.21.1 (NeoForge/Fabric), 1.20.1 (Forge/Fabric)

---

## New

- **Bigger minimap.** Settings, Minimap, **Size** now goes up to 512 GUI pixels (was 320). If the screen is
  too small for the size you pick, the minimap shrinks to fit instead of running off the edge.
- **Move Below Effect Icons** (on by default). A top-right minimap moves down so it doesn't cover the
  status-effect icons, as before. Turn it off in Settings, Minimap to keep the minimap in place.

### Upgrade Notes

1. Replace the 2.1.0 jar with the matching **2.2.0** jar. No config reset required; older config files keep
   the current behaviour.

---

# Remnants Minimap v2.1.0

**Supported MC Versions:** 26.3, 26.2, 26.1.2, 1.21.1 (NeoForge/Fabric), 1.20.1 (Forge/Fabric)

---

## New

- **Teleport from the world map (operators).** Right-click explored land or a marker on the world map,
  choose **Teleport here** and confirm. The server decides: it needs the operator level of `/tp` (or a
  permission node), checks the dimension and the world border, loads the area first and lands you on a safe
  block, never in lava, fire or the void. In single-player it needs cheats. Logged like `/tp`. On servers it
  needs Remnants Minimap installed on the server too; the action is not offered elsewhere.
  Settings are in the new `config/remnantminimaps-server.json`. See `docs/map-teleport.md`.
- **Pre-load the map (single-player).** `/remnantmap preload <radius>` fills in the map around you from your
  world save without walking there; `status` and `cancel` show and stop it. It only reads land that already
  exists, never generates terrain and never loads chunks into the world. Limits: Pre-load Radius (default
  1024 blocks) and Pre-load Speed (default 8 chunks per tick) in the Performance settings.
  See `docs/map-preload.md`.
- **Import waypoints from Xaero's Minimap.** Settings, Markers, **Import waypoints** reads the waypoint files
  Xaero's Minimap saved on your computer, shows what would be imported, backs up your markers and then adds
  them. Existing markers are never changed. Xaero's World Map tiles are not imported.
  See `docs/xaero-import.md`.

## Changed

- Remnants Minimap now also loads on dedicated servers (Fabric `environment` is `*`, NeoForge and Forge
  register a both-sides entry point). It stays optional on both sides: vanilla clients can join a server
  with it, and it works on servers without it as before.
- Other mods can refuse a map teleport through `io.nightbeam.remnantminimaps.api.MapTeleportGuard`.

### Upgrade Notes

1. Replace `remnantminimaps-*-2.0.1.jar` (or 2.0.0) with the matching **2.1.0** jar. No config reset required.
2. Server owners: installing the jar on the server is only needed for map teleport. It is on for operators
   (level 2) by default; set `"enabled": false` in `config/remnantminimaps-server.json` to turn it off.

---

# Remnants Minimap v2.0.1

**Supported MC Versions:** 26.3 (Fabric/NeoForge). Other versions are unchanged from 2.0.0.

---

## Fixed (Minecraft 26.3)

- Clicking an emblem or a colour in the marker editor now applies it. Hover highlighted them, but clicks were ignored.
- World map: left click places beacons and drags the map again, and the marker menu opens on right click instead
  of left click. In the marker list, right click opens a marker's menu again.
- Settings options cycle forward on left click and backward on right click again.

Minecraft 26.3 numbers mouse buttons from 1 (left 1, middle 2, right 3); the 26.3 port still checked the older
numbers (left 0, right 1). The 26.3 code now uses Minecraft's own button constants.

---

# Remnants Minimap v2.0.0

**Supported MC Versions:** 26.3, 26.2, 26.1.2, 1.21.1 (NeoForge/Fabric), 1.20.1 (Forge/Fabric)

---

Odyssey Map is now **Remnants Minimap** (mod id `remnantminimaps`, package `io.nightbeam.remnantminimaps`),
rebuilt from scratch around an Elden Ring style map.

## New

- Parchment cartography: muted palette, relief shading, contour lines, engraved water, ink coastlines,
  building footprints and roads. Classic and vivid palettes available.
- Explored terrain is saved per world and dimension and fades into fog at its edges.
- Round gilded minimap (or square chart) with smooth sub-pixel rotation and scrolling, animated zoom,
  cardinal letters, time of day, coordinates and optional biome.
- Full-screen world map with inertia panning, zoom toward the cursor, overview tiles for far zoom levels,
  compass rose, day-cycle dial, scale bar, control hints and cloud corners.
- Beacons (left click on the world map), marker menu (right click), Sites of Grace and 30 marker emblems.
- Grace and marker list with search and category filters.
- Pillars of light in the world for beacons, graces and bloodstains, pulled to the horizon when far away.
- Automatic bloodstain markers on death and a resting-place marker at your last bed.
- Radar for players and, optionally, hostile and passive mobs.
- New settings screen; also reachable from the NeoForge and Forge mod lists.

## Changed

- Uses the official Fabric, NeoForge and Forge HUD, key mapping, chunk and level-render hooks; the only mixins left
  are a GUI accessor on 26.x and a HUD hook below the chat on Fabric 1.21.1 and 1.20.1.
- Minecraft 26.3, 26.2, 26.1.2, 1.21.1 and 1.20.1 are supported in this release, with the same features and data formats.

### Upgrade Notes

1. Remove `odysseymap-*.jar` and install the matching `remnantminimaps-*.jar`.
2. Settings and waypoints from Odyssey Map are not migrated; the map is rebuilt as you explore.

---
# Odyssey Map v1.3.0

**Release Date:** September 3, 2026  
**Supported MC Versions:** 1.20.1 (Forge/Fabric), 1.21.1 (NeoForge/Fabric), 26.1.2 (NeoForge/Fabric), 26.2 (NeoForge/Fabric)

---

## License

- Relicensed the project from **GPL-3.0-only** to **Apache License 2.0**.
- Added standard OSS contributor docs (NOTICE, CONTRIBUTING.md, CODE_OF_CONDUCT.md, .github/SECURITY.md).

## Build / packaging

- Added root Gradle aggregator (uildAll → ll-jars/) covering all four version roots.
- Added local Modrinth + CurseForge upload script.
- Removed committed release jars and MultiLoader template READMEs.

### Upgrade Notes

1. Replace any `odysseymap-*-1.2.2.jar` with the matching **1.3.0** loader jar.
2. No config reset required.

---
# Odyssey Map v1.2.2

**Release Date:** August 27, 2026  
**Supported MC Versions:** 1.20.1 (Forge/Fabric), 1.21.1 (NeoForge/Fabric), 26.1.2 (NeoForge/Fabric), 26.2 (NeoForge/Fabric)

---

## Bug Fixes

- **Fixed MC 26.2 NeoForge/Fabric startup crash** â€” `MixinGui` targeted an obsolete `extractRenderState(GuiGraphicsExtractor, DeltaTracker)` descriptor. Vanilla 26.2 uses `extractRenderState(DeltaTracker, boolean, boolean)` and builds `GuiGraphicsExtractor` locally. The mixin now matches that signature, shadows `guiRenderState`, and draws the minimap before `applyCursor`.

### Upgrade Notes

1. Replace `odysseymap-*-26.2-1.2.1.jar` with the matching **1.2.2** loader jar.
2. No config reset required.

---

# Odyssey Map v1.2.1

**Release Date:** July 16, 2026  
**Supported MC Versions:** 1.20.1 (Forge/Fabric), 1.21.1 (NeoForge/Fabric), 26.1.2 (NeoForge/Fabric), 26.2 (NeoForge/Fabric)

---

## Bug Fixes

- **Fixed MC 26.2 client crash on launch (Fabric/NeoForge)** â€” `GameRendererAccessor` shadowed `mainCamera` as an interface field, which Java treats as `static`. Mixin rejected the apply with `STATIC modifier of @Shadow field mainCamera does not match the target`. Removed the broken accessor and now use the public `GameRenderer.mainCamera()` method.
- **Hardened LevelRenderer access on MC 26.2** â€” Replaced the same static `@Shadow` field pattern on `LevelRendererAccessor.submitNodeStorage` with a proper `@Accessor` getter so world waypoint rendering cannot hit the same mixin failure.

## Technical Changes

- Deleted `GameRendererAccessor` (Fabric + NeoForge) for MC 26.2.
- `MixinGameRenderer` now reads the camera via `mc.gameRenderer.mainCamera()`.
- `LevelRendererAccessor` uses `@Accessor("submitNodeStorage")` instead of an interface `@Shadow` field.

---

# Odyssey Map v1.2.0

**Release Date:** June 24, 2026  
**Supported MC Versions:** 1.20.1 (Forge/Fabric), 1.21.1 (NeoForge/Fabric), 26.1.2 (NeoForge/Fabric), 26.2 (NeoForge/Fabric)

---

## New Features

- **In-Game Settings Screen (MapSettingsScreen)** â€” A comprehensive configuration UI screen directly accessible inside Minecraft. Players no longer need to edit `config.json` manually in their mod folders.
  - Accessible via a new `Settings` button on the Fullscreen Map top bar.
  - Bound to the default `O` key (fully rebindable in standard Controls config).
  - Divided into 4 categorical tabs:
    - **Minimap**: Toggle minimap HUD, adjust size (64-512px), screen corner position, shape (circle/square), zoom, rotation mode, transparency, and show/hide options.
    - **HUD & Markers**: Toggle overlays (compass, coordinates) and configure individual marker visibility (players, waypoints, death, beds, portals, structures, entities, distance overlays, and clamping).
    - **Fullscreen Map**: Enable/disable map features, default zoom level, grid display, max waypoint limit, and safe render mode.
    - **Performance**: Configure performance preset presets, scan interval, columns per tick, border thickness, and custom border color (Hex ARGB field with a live color swatch).
  - **Auto-Saving**: Any changed options save automatically to the configuration file on click and apply in-game immediately without requiring client restarts.

## Technical Improvements

- Custom standalone screen implementation per version in the `common` subproject package `dev.nightbeam.odysseymap.gui` ensuring full compatibility across Fabric, Forge, and NeoForge mod loaders.
- Updated English locale keys in `en_us.json` for settings key mappings.

---

# Odyssey Map v1.1.0

**Release Date:** June 17, 2026  
**Supported MC Versions:** 1.20.1 (Forge/Fabric), 1.21.1 (NeoForge/Fabric), 26.1.2 (NeoForge/Fabric)

---

## Bug Fixes

- **Fixed fullscreen map crash (MC 26.1.2)** â€” Texture composition was running on the deferred GUI render thread, violating the new rendering pipeline. Moved `compose()` and `upload()` to the client tick thread via a new `FullscreenMapRenderer` coordinator class.
- **Fixed thread safety in TileCache** â€” Replaced `HashMap` with `ConcurrentHashMap` and made `currentDimension` volatile to prevent concurrent modification during map rendering.
- **Fixed texture upload/register crashes** â€” Wrapped `DynamicTexture.upload()` and `TextureManager.register()` in try-catch blocks with a `textureReady` flag to prevent hard crashes on GPU upload failures.
- **Fixed NullPointerException in player head rendering** â€” Added null checks for skin data (`getSkin().body().texturePath()` / `getSkin().texture()`) before blitting player head icons, with a fallback to a simple dot marker.
- **Fixed fullscreen map opening without player/level** â€” Added guards in `onOpenFullscreen()` to prevent opening the map when player or level is null.
- **Fixed minimum map dimensions** â€” Clamped fullscreen map panel to a minimum of 64x64 pixels to prevent degenerate rendering on small window sizes.

## Improvements

- **Fullscreen map UI refresh:**
  - Added a bordered frame around the map panel
  - Added a close button (X) in the top-right corner
  - Added zoom +/- buttons below the Recenter button
  - Added current zoom level display
  - Added current dimension label in the bottom-left corner
- **"Loading map..." fallback** â€” Shows a centered loading message when the map texture is not yet ready, instead of rendering nothing.
- **Safe render mode** â€” New config option `map.safeRenderMode` that throttles fullscreen map composition to every 3 ticks, skips the player head blit, and uses simple dot markers to reduce GPU load.
- **Configurable waypoint rendering limits** â€” New `map.maxWaypointsRendered` option (default 100) caps how many waypoints are drawn on the fullscreen map to prevent frame drops in waypoint-heavy worlds.
- **Null-safe fullscreen map opening** â€” The fullscreen map keybind now checks for player/level availability and config gates before opening.

## New Features

- **Waypoint search** â€” A search box in the fullscreen map sidebar filters waypoints by name in real time.
- **Waypoint favorites** â€” Click the star icon on any waypoint to favorite it. Favorites sort to the top of the list and are persisted to disk.
- **Waypoint visibility toggle** â€” Click the eye icon to hide/show individual waypoints without deleting them. Hidden waypoints are still saved but not rendered on the map.
- **New config options (under `map` section):**
  - `map.fullscreenEnabled` â€” Enable/disable the fullscreen map (default: true)
  - `map.showCoordinates` â€” Show coordinates overlay on fullscreen map (default: true)
  - `map.showWaypoints` â€” Show waypoints on fullscreen map (default: true)
  - `map.showPlayerMarker` â€” Show player marker on fullscreen map (default: true)
  - `map.maxWaypointsRendered` â€” Max waypoints rendered (default: 100)
  - `map.safeRenderMode` â€” Reduce rendering load (default: false)

## Technical Changes

- New `FullscreenMapRenderer` class handles deferred texture composition with dirty-flag caching and safe-mode throttling.
- `MinimapTexture` now exposes `isTextureReady()` for callers to check texture availability before blitting.
- `Marker` class gained `favorite` field with getter/setter.
- `MarkerManager` gained `toggleFavorite()` and `toggleVisibility()` methods.
- `MarkerStorage` now serializes/deserializes `visible` and `favorite` fields (backward compatible with old save files).
- `MarkerListWidget` rewritten with search filtering, favorite-first sorting, and clickable star/eye icons.
- Config values with `map.` prefix are serialized into a nested JSON object for cleaner config files.
- Updated `en_us.json` lang file with new translation keys.

