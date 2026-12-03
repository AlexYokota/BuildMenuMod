package BuildMenu.modclass.blueprint;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuBlueprintStore {

    private static final Map<PlayerMob, List<BuildMenuBlueprint>> blueprints = new HashMap<>();
    private static final Map<PlayerMob, Integer> nextID = new HashMap<>();

    private static List<BuildMenuBlueprint> getList(PlayerMob player) {
        return blueprints.computeIfAbsent(player, p -> new ArrayList<>());
    }

    private static int nextID(PlayerMob player) {
        int id = nextID.getOrDefault(player, 0);
        nextID.put(player, id + 1);
        return id;
    }

    public static List<BuildMenuBlueprint> getBlueprints(PlayerMob player) {
        return getList(player);
    }

    public static BuildMenuBlueprint getBlueprint(PlayerMob player, int id) {
        for (BuildMenuBlueprint blueprint : getList(player)) {
            if (blueprint.id == id) {
                return blueprint;
            }
        }
        return null;
    }

    public static BuildMenuBlueprint create(PlayerMob player, String script, String previewImage) {
        return BuildMenuBlueprintStore.createWithName(player, "New Blueprint", script, previewImage);
    }

    public static BuildMenuBlueprint createWithName(PlayerMob player, String desiredName, String script, String previewImage) {
        String baseName = (desiredName == null || desiredName.trim().isEmpty()) ? "New Blueprint" : desiredName.trim();
        if (baseName.length() > BuildMenuBlueprint.MAX_NAME_LENGTH) {
            baseName = baseName.substring(0, BuildMenuBlueprint.MAX_NAME_LENGTH);
        }
        String name = BuildMenuBlueprintStore.generateUniqueName(player, baseName, -1);
        BuildMenuBlueprint blueprint = new BuildMenuBlueprint(BuildMenuBlueprintStore.nextID(player), name, script, previewImage);
        getList(player).add(blueprint);
        return blueprint;
    }

    public static boolean rename(PlayerMob player, int id, String newName) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintStore.getBlueprint(player, id);
        if (blueprint == null || newName == null || newName.isEmpty() || newName.length() > BuildMenuBlueprint.MAX_NAME_LENGTH) {
            return false;
        }
        blueprint.name = BuildMenuBlueprintStore.generateUniqueName(player, newName, id);
        return true;
    }

    public static boolean updateScript(PlayerMob player, int id, String script) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintStore.getBlueprint(player, id);
        if (blueprint == null || script == null || script.isEmpty()) {
            return false;
        }
        blueprint.script = script;
        return true;
    }

    public static boolean updatePreviewImage(PlayerMob player, int id, String previewImage) {
        BuildMenuBlueprint blueprint = BuildMenuBlueprintStore.getBlueprint(player, id);
        if (blueprint == null) {
            return false;
        }
        blueprint.previewImage = previewImage == null ? "" : previewImage;
        blueprint.hasPreview = !blueprint.previewImage.isEmpty();
        return true;
    }

    public static boolean delete(PlayerMob player, int id) {
        return getList(player).removeIf(blueprint -> blueprint.id == id);
    }

    private static boolean isNameTaken(PlayerMob player, String name, int excludeID) {
        for (BuildMenuBlueprint blueprint : getList(player)) {
            if (blueprint.id != excludeID && blueprint.name.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static String generateUniqueName(PlayerMob player, String base, int excludeID) {
        if (!BuildMenuBlueprintStore.isNameTaken(player, base, excludeID)) {
            return base;
        }
        int suffix = 1;
        while (BuildMenuBlueprintStore.isNameTaken(player, base + " " + suffix, excludeID)) {
            ++suffix;
        }
        return base + " " + suffix;
    }

    public static void loadForPlayer(PlayerMob player, List<BuildMenuBlueprint> loaded, int nextIDAfterLoad) {
        blueprints.put(player, loaded);
        nextID.put(player, nextIDAfterLoad);
    }
}