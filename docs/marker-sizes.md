# Marker sizes and map coordinates

## Icon size per marker group

Every marker belongs to one of the nine groups that the world map's list (`G`) filters by. Each group has
its own size, on top of the global **Icon Size**, so the places that matter to you can stand out.

Settings, **Markers**: one row per group, **Icon Size: Graces**, **Icon Size: Threats** and so on. Each
goes from 50% to 250% in steps of 25%. The default is 100% for every group, which looks exactly like
before.

| Group | Key | Markers in it |
| --- | --- | --- |
| Graces | `graces` | Site of Grace |
| Beacons | `beacons` | the golden beacon |
| Bloodstains | `deaths` | bloodstains (where you died) |
| Rest & Home | `rest` | Bed (including the automatic resting place), Home, Camp |
| Settlements | `settlements` | Village, Castle, Church, Ruins, Tower |
| Dungeons | `dungeons` | Cave, Catacombs, Portal, Waygate |
| Threats | `threats` | Boss, Danger, Battle |
| Resources | `resources` | Treasure, Mine, Forge, Farm, Merchant, Spring |
| Landmarks | `landmarks` | Marker, Great Tree, Ship, Star, Banner, Summit, Unknown, Lookout |

A marker's group comes from its emblem: changing a marker's emblem in the editor moves it to that
emblem's group.

The size applies wherever markers are drawn on a map:

- the **world map**, where the area you can hover and click (to select, open the menu or teleport) grows
  and shrinks with the icon, and larger groups are drawn over smaller ones;
- the **minimap**, including markers pinned to its rim.

The marker list beside the world map and the marker editor keep their fixed icon size, and pillars of
light in the world are not affected.

In `config/remnantminimaps.json` the sizes are a map from group key to multiplier. Missing groups use
`1.0`, values outside 0.5 to 2.5 are clamped, and unknown keys are dropped:

```json
"iconScale": 1.0,
"markerGroupScale": {
  "graces": 1.5,
  "beacons": 1.0,
  "deaths": 1.0,
  "rest": 1.0,
  "settlements": 1.0,
  "dungeons": 1.25,
  "threats": 2.0,
  "resources": 1.0,
  "landmarks": 1.0
}
```

The drawn size is the map's own icon size times `iconScale` times the group's value.

## Cursor coordinates on the world map

The world map writes the block position under the cursor (`X  Y  Z`, or `X  Z` over unexplored land) at
the bottom of the screen. To hide it, turn off Settings, **Minimap**, **World Map Coordinates** (just
below **Coordinates**, which controls the line under the minimap).

| Setting (`config/remnantminimaps.json`) | Default | Settings screen |
| --- | --- | --- |
| `worldMapCoordinates` | `true` (shown) | Minimap, **World Map Coordinates** |
| `minimapCoordinates` | `true` (shown) | Minimap, **Coordinates** |

This takes the place of the `map.showCoordinates` option of the old Odyssey Map 1.x, which is no longer
read.
