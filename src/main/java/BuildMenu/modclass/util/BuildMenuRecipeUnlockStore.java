package BuildMenu.modclass.util;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import necesse.entity.mobs.PlayerMob;

public class BuildMenuRecipeUnlockStore {

    private static final Map<PlayerMob, HashSet<Integer>> unlocks = new HashMap<>();

    private static HashSet<Integer> getSet(PlayerMob player) {
        return unlocks.computeIfAbsent(player, p -> new HashSet<>());
    }

    public static HashSet<Integer> getUnlocks(PlayerMob player) {
        return getSet(player);
    }

    public static void addUnlocks(PlayerMob player, Collection<Integer> hashes) {
        getSet(player).addAll(hashes);
    }

    public static void loadForPlayer(PlayerMob player, HashSet<Integer> loaded) {
        unlocks.put(player, loaded);
    }
}