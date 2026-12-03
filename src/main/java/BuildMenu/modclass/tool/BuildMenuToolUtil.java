package BuildMenu.modclass.tool;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.ui.BuildingMenuForm;
import necesse.engine.gameTool.GameTool;
import necesse.engine.gameTool.GameToolManager;
import necesse.entity.Entity;
import necesse.engine.util.GameMath;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.Item;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import necesse.level.maps.presets.Preset;

public class BuildMenuToolUtil {

    private static BuildMenuPlaceGameTool placeTool;
    private static BuildMenuMoveGameTool moveTool;
    private static BuildMenuDeleteGameTool deleteTool;
    private static BuildMenuTileDeleteGameTool tileDeleteTool;
    private static BuildMenuPipetteGameTool pipetteTool;
    private static BuildMenuCopyGameTool copyTool;
    private static BuildMenuPasteGameTool pasteTool;

    public static void startPlaceTool(BuildingMenuForm menuForm, InventoryItem item) {
        BuildMenuToolUtil.endTools();
        placeTool = new BuildMenuPlaceGameTool(menuForm, item);
        GameToolManager.setGameTool((GameTool) placeTool);
    }

    public static void startMoveTool(BuildingMenuForm menuForm) {
        BuildMenuToolUtil.endTools();
        moveTool = new BuildMenuMoveGameTool(menuForm);
        GameToolManager.setGameTool((GameTool) moveTool);
    }

    public static void startDeleteTool(BuildingMenuForm menuForm) {
        BuildMenuToolUtil.endTools();
        deleteTool = new BuildMenuDeleteGameTool(menuForm);
        GameToolManager.setGameTool((GameTool) deleteTool);
    }

    public static void startTileDeleteTool(BuildingMenuForm menuForm) {
        BuildMenuToolUtil.endTools();
        tileDeleteTool = new BuildMenuTileDeleteGameTool(menuForm);
        GameToolManager.setGameTool((GameTool) tileDeleteTool);
    }

    public static void startPipetteTool(BuildingMenuForm menuForm) {
        BuildMenuToolUtil.endTools();
        pipetteTool = new BuildMenuPipetteGameTool(menuForm);
        GameToolManager.setGameTool((GameTool) pipetteTool);
    }

    public static void startCopyTool(BuildingMenuForm menuForm) {
        BuildMenuToolUtil.endTools();
        menuForm.setHidden(true);
        copyTool = new BuildMenuCopyGameTool(menuForm);
        GameToolManager.setGameTool((GameTool) copyTool);
    }

    public static void startPasteTool(int blueprintID, String script) {
        BuildMenuToolUtil.endTools();
        BuildingMenuForm menuForm = BuildingMenuForm.getActiveInstance();
        boolean restoreBuildMenu = menuForm != null && !menuForm.isHidden();
        if (menuForm != null) {
            menuForm.setHidden(true);
        }
        pasteTool = new BuildMenuPasteGameTool(blueprintID, script, restoreBuildMenu);
        GameToolManager.setGameTool((GameTool) pasteTool);
    }

    public static void endTools() {
        if (placeTool != null) {
            GameToolManager.clearGameTool((GameTool) placeTool);
            placeTool = null;
        }
        if (moveTool != null) {
            GameToolManager.clearGameTool((GameTool) moveTool);
            moveTool = null;
        }
        if (deleteTool != null) {
            GameToolManager.clearGameTool((GameTool) deleteTool);
            deleteTool = null;
        }
        if (tileDeleteTool != null) {
            GameToolManager.clearGameTool((GameTool) tileDeleteTool);
            tileDeleteTool = null;
        }
        if (pipetteTool != null) {
            GameToolManager.clearGameTool((GameTool) pipetteTool);
            pipetteTool = null;
        }
        if (copyTool != null) {
            GameToolManager.clearGameTool((GameTool) copyTool);
            copyTool = null;
        }
        if (pasteTool != null) {
            GameToolManager.clearGameTool((GameTool) pasteTool);
            pasteTool = null;
        }
    }

    public static void grantMergedDrops(PlayerMob player, HashMap<Item, Integer> drops) {
        if (player == null || drops == null || drops.isEmpty()) {
            return;
        }
        for (Map.Entry<Item, Integer> entry : drops.entrySet()) {
            player.getInv().addItemsDropRemaining(
                    new InventoryItem(entry.getKey(), entry.getValue()),
                    "buildmenublueprintreplace", (Entity) player, false, false);
        }
    }

    public static int[] clampDragBounds(int startTileX, int startTileY, int endTileX, int endTileY, int maxSide) {
        int deltaX = endTileX - startTileX;
        if (deltaX > maxSide - 1) {
            deltaX = maxSide - 1;
        } else if (deltaX < -(maxSide - 1)) {
            deltaX = -(maxSide - 1);
        }
        int deltaY = endTileY - startTileY;
        if (deltaY > maxSide - 1) {
            deltaY = maxSide - 1;
        } else if (deltaY < -(maxSide - 1)) {
            deltaY = -(maxSide - 1);
        }
        int clampedEndX = startTileX + deltaX;
        int clampedEndY = startTileY + deltaY;
        return new int[]{
                Math.min(startTileX, clampedEndX),
                Math.min(startTileY, clampedEndY),
                Math.max(startTileX, clampedEndX),
                Math.max(startTileY, clampedEndY)
        };
    }

    public static GameTooltips createAreaSizeTooltip(int minX, int minY, int maxX, int maxY) {
        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        if (width <= 1 && height <= 1) {
            return null;
        }
        GameTooltipManager.setTooltipFocusOffset(15, 0);
        return new StringTooltips(width + "x" + height);
    }

    public static GameTooltips createDragSizeTooltip(int startTileX, int startTileY, int mouseX, int mouseY, int maxSide) {
        int[] bounds = clampDragBounds(startTileX, startTileY,
                GameMath.getTileCoordinate(mouseX), GameMath.getTileCoordinate(mouseY), maxSide);
        return createAreaSizeTooltip(bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    public static HashMap<Item, Integer> computeRedundantPlacementDrops(Level level, BuildMenuBlueprintPreset preset, int targetTileX, int targetTileY) {
        HashMap<Item, Integer> extraDrops = new HashMap<>();
        for (int layer = 0; layer < preset.objects.length; ++layer) {
            for (int x = 0; x < preset.width; ++x) {
                for (int y = 0; y < preset.height; ++y) {
                    int presetObject = Preset.getInt(preset.objects[layer], preset.width, x, y);
                    if (presetObject <= 0) {
                        continue;
                    }
                    int tileX = targetTileX + x;
                    int tileY = targetTileY + y;
                    if (!level.isTileWithinBounds(tileX, tileY)) {
                        continue;
                    }
                    GameObject existing = level.getObject(layer, tileX, tileY);
                    if (existing == null || existing.getID() != presetObject) {
                        continue;
                    }
                    ArrayList<InventoryItem> drops = existing.getCombinedDroppedItems(level, layer, tileX, tileY, "buildmenumoveredundant");
                    for (InventoryItem drop : drops) {
                        if (drop == null || drop.item == null || drop.getAmount() <= 0) {
                            continue;
                        }
                        extraDrops.merge(drop.item, drop.getAmount(), Integer::sum);
                    }
                }
            }
        }
        return extraDrops;
    }
}