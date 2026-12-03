package BuildMenu.modclass.tool;

import java.util.List;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.entity.mobs.PlayerMob;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.level.gameObject.ObjectPlaceOption;
import necesse.level.maps.Level;

public class BuildMenuPlacementUtil {

    public static class PlacementResult {
        public final ObjectPlaceOption po;
        public final int layerID;

        public PlacementResult(ObjectPlaceOption po, int layerID) {
            this.po = po;
            this.layerID = layerID;
        }
    }

    public static ObjectPlaceOption pickPreviewOption(ObjectItem objectItem, Level level, int x, int y,
                                                        InventoryItem item, PlayerMob player, int rotation) {
        List<ObjectPlaceOption> placeOptions = objectItem.getPlaceOptions(level, x, y, player, rotation, true);
        ObjectPlaceOption bestReplaceOption = null;
        for (ObjectPlaceOption po : placeOptions) {
            for (int layer : po.object.getValidObjectLayers()) {
                String error = po.object.canPlace(level, layer, po.tileX, po.tileY, po.rotation, true, false);
                if (error == null) {
                    return po;
                }
                if (bestReplaceOption == null && objectItem.canReplace(
                        po.object, level, layer, po.tileX, po.tileY, po.rotation, player, null, true, item, error)) {
                    bestReplaceOption = po;
                }
            }
        }
        if (bestReplaceOption != null) {
            return bestReplaceOption;
        }
        return placeOptions.isEmpty() ? null : placeOptions.get(0);
    }

    public static PlacementResult resolveServerPlacement(ObjectItem objectItem, Level level, int x, int y,
                                                           InventoryItem item, PlayerMob player, int rotation) {
        List<ObjectPlaceOption> placeOptions = objectItem.getPlaceOptions(level, x, y, player, rotation, true);
        for (ObjectPlaceOption po : placeOptions) {
            for (int layer : po.object.getValidObjectLayers()) {
                String error = po.object.canPlace(level, layer, po.tileX, po.tileY, po.rotation, true, false);
                if (error == null) {
                    return new PlacementResult(po, layer);
                }
            }
        }
        return null;
    }
}