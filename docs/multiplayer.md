# Multiplayer: hosted worlds, shared markers and a map item

## Maps of worlds your friends host

Before 2.4.0 the map of a multiplayer world was kept under the server's address. That address changes every
time a friend opens a world to LAN (a new port) or through a tunnel (a new name), so guests started with an
empty map and no markers each time. The old maps were not deleted, only no longer found.

Now the world has an id of its own, saved with it, and guests' maps go by that id.

- **The host (or server) and the guests all need 2.4.0 or newer.** Without it on the host's side the map still
  goes by the address, as before.
- **Maps you already have are kept.** The first time a server tells its id, the map you had for its address
  becomes the map of that world. Nothing is moved or deleted.
- A world that was reset, or another world behind the same address (a proxy network), gets a map of its own.
- When you join a server without the mod, the map appears about two seconds after you do: that is how long
  it waits to hear which world this is.

Which folder belongs to which world is listed in `remnantminimaps/worlds/links.json` in the game directory. The
id itself is in `remnantminimaps/world-id.txt` in the world's folder, so it moves along when the world is moved
or copied. If you hand out a ready-made world (a map download or a pack's template world), delete that file
first, so every copy gets an id of its own.

### Getting the older maps back

While you are in the world, run `/remnantmap recover`. It counts the maps older versions left behind for the
same host at other ports. If all of them are of this world, `/remnantmap recover confirm` adds their markers and
explored land to the current map.

- What you have now wins: no marker is changed, and a region (256x256 blocks) already on your map is not replaced.
- The old folders are only read, never changed.
- If that host also opens other worlds, their maps would be mixed in, which is why it asks first.
- Worlds reached through a tunnel had a different name each time, so their old maps can't be found this way.

## Sharing a marker

Right-click a marker on the world map (or in the list beside it) and choose **Share in chat**. The chat opens
with the marker written out:

```
Map marker: Home base [120, 64, -340] in minecraft:overworld (home, #e9dfc6)
```

Press Enter to send it to everyone, or put `/msg <player>` in front of it to send it to one person. Nothing is
sent until you do.

Players with the mod get a line below it with **[Add to map]**; one click adds the marker to their own map.
Players without the mod can still read where it is. The server needs nothing, and markers are never added by
themselves. To stop the offers, turn off Settings, **Markers**, **Shared Markers** (`sharedMarkerOffers`).

## Maps that need an item

For packs where a map has to be earned, the maps can be limited to players who carry an item, in the
inventory, a hand or an accessory slot (Curios, Trinkets or Accessories). **Off by default.**

It is a server setting, in `config/remnantminimaps-server.json`: on the server, or in the game's own `config`
folder for single-player and hosted worlds. It is read when the server or world starts.

```json
{
  "mapItem": {
    "required": true,
    "items": ["minecraft:filled_map", "minecraft:map"],
    "worldMap": true
  }
}
```

| Key | Default | Meaning |
| --- | --- | --- |
| `mapItem.required` | `false` | `true` hides the minimap from players who don't carry one of the items. |
| `mapItem.items` | `minecraft:filled_map`, `minecraft:map` | Item ids, or item tags with a leading `#`. Any one of them is enough. Up to 64. |
| `mapItem.worldMap` | `true` | The world map and placing markers need the item too. `false` limits only the minimap. |

The land around the player is still charted without the item, so nothing is missing once they have it. Which
items fit an accessory slot is up to that mod: for a map in a Curios slot, add it to a Curios item tag in your
pack's datapack. Players need 2.4.0 or newer for the rule to apply to them.

## Network

One small message from the server to each player with the mod, once after joining: `remnantminimaps:world_info`
(the world's id and the map item rule). The channel is optional, so vanilla clients and servers are unaffected.
