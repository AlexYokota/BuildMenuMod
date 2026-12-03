package BuildMenu.modclass.util;

import java.util.HashSet;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockRequest;
import BuildMenu.modclass.packet.PacketBuildMenuRecipeUnlockUpload;
import necesse.inventory.item.Item;
import necesse.inventory.recipe.Recipe;
import necesse.inventory.recipe.Recipes;
import necesse.level.maps.Level;

public class BuildMenuRecipeUnlockClientUtil {

    private static final long UPLOAD_DEBOUNCE_MS = 800L;

    private static final HashSet<Integer> knownRecipeHashes = new HashSet<>();
    private static final HashSet<Integer> pendingUpload = new HashSet<>();
    private static long lastNewDiscoveryTime;
    private static boolean uploadInFlight;
    private static boolean initialSyncRequested;

    public static void onRecipeSeen(int recipeHash) {
        if (knownRecipeHashes.contains(recipeHash)) {
            return;
        }
        knownRecipeHashes.add(recipeHash);
        pendingUpload.add(recipeHash);
        lastNewDiscoveryTime = System.currentTimeMillis();
    }

        public static void onSyncReceived(HashSet<Integer> recipeHashes) {
        knownRecipeHashes.addAll(recipeHashes);
    }

    public static boolean hasUnlockedAnyRecipeForItem(Item item) {
        for (Recipe recipe : Recipes.getRecipesFromResult(item.getID())) {
            if (knownRecipeHashes.contains(recipe.getRecipeHash())) {
                return true;
            }
        }
        return false;
    }

    public static void requestInitialSyncOnce(Level level) {
        if (initialSyncRequested) {
            return;
        }
        initialSyncRequested = true;
        level.getClient().network.sendPacket(new PacketBuildMenuRecipeUnlockRequest());
    }

    public static void tick(Level level) {
        if (uploadInFlight || pendingUpload.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastNewDiscoveryTime < UPLOAD_DEBOUNCE_MS) {
            return;
        }
        HashSet<Integer> batch = new HashSet<>(pendingUpload);
        pendingUpload.clear();
        uploadInFlight = true;
        long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
        PacketBuildMenuRecipeUnlockUpload uploadPacket = new PacketBuildMenuRecipeUnlockUpload(requestID, batch);
        level.getClient().network.sendPacket(uploadPacket);
        BuildMenuReliabilityClientUtil.trackRequest(requestID,
                () -> level.getClient().network.sendPacket(uploadPacket),
                extra -> uploadInFlight = false,
                () -> {
                    uploadInFlight = false;
                    pendingUpload.addAll(batch);
                    level.getClient().chat.addMessage("[BuildMenu] Could not sync newly unlocked recipes to the server. Will retry.");
                });
    }

        public static void resetForNewSession() {
        knownRecipeHashes.clear();
        pendingUpload.clear();
        uploadInFlight = false;
        initialSyncRequested = false;
        lastNewDiscoveryTime = 0L;
    }
}