package io.nightbeam.remnantminimaps.core.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Which map folder belongs to which server world, persisted as {@code worlds/links.json} on the client.
 *
 * <p>Folders used to be named after the address alone. The first time a server tells its world id, the
 * folder already used for that address is kept for it, so nobody loses a map by updating. Worlds
 * without such a folder get one named after the id, which stays the same whatever the address becomes.
 */
public final class WorldLinks {
    public static final String FILE = "links.json";
    /** Prefix of the folders of multiplayer worlds. */
    public static final String MULTIPLAYER = "mp_";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Pattern FOLDER = Pattern.compile("mp_[a-z0-9._-]+");

    private static final class FileModel {
        int version = 1;
        Map<String, String> links = new LinkedHashMap<>();
    }

    private final Path worlds;
    private final Consumer<Exception> onError;
    private final Map<String, String> links = new LinkedHashMap<>();

    public WorldLinks(Path worlds, Consumer<Exception> onError) {
        this.worlds = worlds;
        this.onError = onError;
        load();
    }

    /**
     * The folder name for a multiplayer world.
     *
     * @param worldId       the id the server sent, or null or anything invalid when it sent none
     * @param addressFolder the folder name made from the address, used when there is no id
     */
    public String folder(String worldId, String addressFolder) {
        if (!WorldIds.isValid(worldId)) {
            return addressFolder;
        }
        String linked = links.get(worldId);
        if (linked != null) {
            return linked;
        }
        // Keep the map made before the server sent an id, unless it already belongs to another world
        // (a server that was reset, or several worlds behind one address).
        boolean adopt = FOLDER.matcher(addressFolder).matches() && !isLinked(addressFolder)
                && Files.isDirectory(worlds.resolve(addressFolder));
        String folder = adopt ? addressFolder : MULTIPLAYER + worldId;
        links.put(worldId, folder);
        save();
        return folder;
    }

    /** True when a known world uses this folder. */
    public boolean isLinked(String folder) {
        return links.containsValue(folder);
    }

    private void load() {
        Path file = worlds.resolve(FILE);
        if (!Files.isRegularFile(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            FileModel model = GSON.fromJson(reader, FileModel.class);
            if (model != null && model.links != null) {
                model.links.forEach((id, folder) -> {
                    if (WorldIds.isValid(id) && folder != null && FOLDER.matcher(folder).matches()) {
                        links.put(id, folder);
                    }
                });
            }
        } catch (IOException | JsonParseException e) {
            onError.accept(e);
        }
    }

    private void save() {
        FileModel model = new FileModel();
        model.links.putAll(links);
        try {
            Files.createDirectories(worlds);
            Path tmp = worlds.resolve(FILE + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(model, writer);
            }
            Files.move(tmp, worlds.resolve(FILE), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            onError.accept(e);
        }
    }
}
