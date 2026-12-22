# Land claims on the map

Claimed land is tinted on the minimap and the world map, with a border in the claim's own color. Hold the
cursor over it on the world map to see whose it is.

It works with **[Open Parties and Claims](https://www.curseforge.com/minecraft/mc-mods/open-parties-and-claims)**
on every supported version, without any setup. The colors and names are the ones players set there, and the
server decides which claims you get to see. Changes show up within a few seconds.

FTB Chunks is not supported: it has no public way for other mods to read its claims on the client, and it
brings a map of its own.

| Setting (`config/remnantminimaps.json`) | Default | Settings screen |
| --- | --- | --- |
| `minimapClaims` | `true` | Minimap, **Land Claims** |
| `worldMapClaims` | `true` | World Map, **Land Claims** |

Without a claims mod nothing changes.

## For other claims mods

Register a source from client setup and answer from what the client knows:

```java
MapClaims.register((dimension, chunkX, chunkZ) -> {
    Land land = ClientLands.at(dimension, chunkX, chunkZ);
    return land == null ? null : new MapClaims.Claim(land.id(), land.color(), land.name());
});
```

`io.nightbeam.remnantminimaps.api.MapClaims` is called on the client thread, about every two seconds for each
chunk in view. Neighbouring chunks with equal keys are drawn as one piece of land. A source that throws is
dropped and logged.
