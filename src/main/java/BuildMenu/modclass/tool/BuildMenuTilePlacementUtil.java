package BuildMenu.modclass.tool;

import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.server.ServerClient;
import necesse.engine.util.GameMath;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.level.maps.Level;

public class BuildMenuTilePlacementUtil {

    public static String canPlaceIgnoringRange(TileItem tileItem, Level level, int x, int y, PlayerMob player, InventoryItem item) {
        int tileX = GameMath.getTileCoordinate(x);
        int tileY = GameMath.getTileCoordinate(y);
        if (!level.isTileWithinBounds(tileX, tileY)) {
            return "outsidelevel";
        }
        if (level.isProtected(tileX, tileY)) {
            return "protected";
        }
        GNDItemMap mapContent = new GNDItemMap();
        tileItem.setupAttackMapContent(mapContent, level, x, y, player, -1, item);
        if (player.isServerClient()) {
            ServerClient client = player.getServerClient();
            level.checkTileAndObjectsHashGNDMap(client, mapContent, tileX, tileY, true);
        }
        String error = tileItem.getTile().canPlace(level, tileX, tileY, true);
        if (error != null) {
            boolean canBuildMenuReplace = level.tileLayer.isPlayerPlaced(tileX, tileY)
                    && tileItem.getTile().canReplace(level, tileX, tileY);
            if (!canBuildMenuReplace) {
                return error;
            }
        }
        return null;
    }
}