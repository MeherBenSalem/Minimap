# Remnants Minimap

![Remnants Minimap](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/icon.png)

### *Chart the Lands Between... in Minecraft.*

**Remnants Minimap** turns your world into a hand-drawn chart in the spirit of the Elden Ring map.
The land is drawn on aged parchment with ink contour lines and engraved seas, framed by a gilded ring,
and Sites of Grace glow gold across the map.

Client-side. It works on any server, singleplayer or multiplayer. Install it on the host or server too to keep everyone's map of worlds that change address, to let operators teleport from the map, or to make the map need an item.

![The round minimap and a pillar of light in the world](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/hud_round.jpg)

---

## Cartography, not screenshots

Most minimaps show a copy of the blocks. Remnants Minimap draws your world the way a cartographer would.

- **Parchment palette:** soft khaki plains, olive forests, pale sand and grey stone instead of saturated block colours.
- **Relief shading and contour lines:** hills and mountains show their shape, and every fourth contour is inked darker.
- **Engraved water:** slate-blue seas with fine wave lines, pale shallows and a second offshore line along the coast.
- **Ink outlines:** coastlines, building footprints and roads are traced in ink.
- **Fog of the unexplored:** land you have not seen yet stays hidden in drifting grey fog, and the edge of your map fades softly into it.
- **Prefer the classic look?** Switch to the *Vivid Parchment* or *Classic* palette at any time.

![Zoomed-out world map: explored land inside the fog of the unexplored](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/worldmap_far.jpg)

---

## The minimap

- A **round map in a gold ring**, or a **square framed chart**.
- **Smooth movement.** The map rotates and scrolls with sub-pixel precision instead of jumping block by block, and zooming is animated.
- **Rotate with your view** or keep **north up**, with N / E / S / W around the rim.
- A **gold arrow** for you and silver arrows for other players.
- **Optional radar** for hostile and passive mobs.
- Your **coordinates**, the **time of day** (*Dawn, Early Day, Noon, Dusk...*) and, optionally, the **biome** below the map.
- **Graces, beacons and bloodstains stay pinned to the rim** when they are out of view, so you always know which way to go.
- Moves down out of the way of your status effect icons.

![Close-up of the round minimap](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/minimap_closeup.jpg)

![The square minimap, north up](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/hud_square.jpg)

---

## The world map

Press **M** to open the full map.

- **Drag to pan.** The map keeps gliding when you let go. You can also pan with WASD.
- **Scroll to zoom toward the cursor**, from single blocks out to your whole explored world. Far zoom levels stay fast.
- **Left click places a golden beacon** that rises as a pillar of light in the world, just like placing a beacon in the Lands Between.
- **Right click opens the marker menu:** add a marker, place or remove the beacon, edit, delete, or return to your position.
- **Operators can teleport from the map:** right click, *Teleport here*, confirm. You land on safe ground, never in lava or the void. Needs cheats in singleplayer, or the mod on the server.
- **Pre-load the map in singleplayer** with `/remnantmap preload <radius>`: it draws land that already exists in your save, without walking there and without generating anything.
- **Press G for the Grace list:** every marker with its distance, a search box, and category filters (Graces, Beacons, Bloodstains, Rest & Home, Settlements, Dungeons, Threats, Resources, Landmarks). Click an entry and the map glides to it.
- A **compass rose**, a **rotating day-and-night dial**, a **scale bar**, cursor coordinates and control hints, all framed by **swirling clouds** in the corners.

![The world map with markers, compass rose and time dial](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/worldmap.jpg)

![The Grace list with search and category filters](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/worldmap_list.jpg)

---

## Markers and pillars of light

- **30 emblems:** Site of Grace, Castle, Church, Ruins, Tower, Village, Cave, Catacombs, Portal, Waygate, Boss, Danger, Battle, Treasure, Mine, Forge, Farm, Merchant, Spring, Great Tree, Summit, Camp, Ship, Banner, Star, Lookout and more.
- **Tint them** with a palette of hues, name them, and choose whether each one shows on the minimap, carries a label, or raises a pillar of light.
- **Pillars of light** rise from graces, beacons and bloodstains, with their name and distance floating beside them. Distant pillars are drawn on the horizon so you can always see them.
- **A Bloodstain is left where you die**, and a **Resting Place marks your last bed**. Both are automatic.
- **Share a marker in chat:** right click it, *Share in chat*, and your friends add it to their own map with one click. Works on any server.
- **Your map of a friend's world is kept** every time they open it again, as long as they have the mod too.
- **Land claims** from Open Parties and Claims are tinted on both maps, with the owner's name under the cursor.
- **Coming from Xaero's Minimap?** Import its waypoints from Settings, Markers, *Import waypoints*. You see what will be added first, and your markers are backed up.

![The marker editor](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/marker_editor.jpg)
![A pillar of light rising from a Site of Grace at dusk](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/pillar_dusk.jpg)

---

## Settings

The settings screen is laid out like the Elden Ring options menu: tabs on the left, ◀ value ▶ rows, and a description of each option at the bottom. Every change applies immediately.

Change the minimap's size, shape, position, zoom, opacity, rotation and icon size. You can also turn individual map details on or off, such as contour lines, relief strength, water engraving, paper grain and ink outlines, and set how much time the mod spends mapping terrain.

On NeoForge, the settings also open from the mod list. On the world map, press **O**.

![The settings screen](https://raw.githubusercontent.com/MeherBenSalem/Minimap/main/docs/curseforge/settings.jpg)

---

## Controls

| Key | Action |
| --- | --- |
| **M** | Open / close the world map |
| **N** | Show / hide the minimap |
| **=** / **-** | Minimap zoom |
| **B** | Place a marker where you stand |
| **Left click** (world map) | Place or remove the beacon, select a marker |
| **Right click** (world map) | Marker menu (and *Teleport here* for operators) |
| **G** (world map) | Grace and marker list |
| **Space** (world map) | Return to your position |
| **H** (world map) | Show / hide control hints |

All keys can be rebound in Controls.

---

## Details

- **Loaders:** Fabric (requires Fabric API) and NeoForge; Fabric and Forge on 1.20.1
- **Minecraft:** 26.3, 26.2, 1.21.1 and 1.20.1
- **Side:** client; optional on servers and hosts (keeps guests' maps when the address changes, map teleport, map item rule)
- **Saved data:** your maps and markers are stored per world in `remnantminimaps/` in your game folder, and settings in `config/remnantminimaps.json`.
- **Performance:** terrain is read within a small time budget each tick, saved in the background, and drawn from mipmapped textures, so the map stays smooth at every zoom level.

**Coming from Odyssey Map?** Remnants Minimap is its full rebuild. Remove the old `odysseymap` jar before installing. Old waypoints are not carried over; the map fills in again as you explore.

---

*Remnants Minimap is a fan-made mod inspired by the look of Elden Ring. It is not affiliated with or endorsed by FromSoftware or Bandai Namco. All art in the mod is original.*

**License:** Apache 2.0
