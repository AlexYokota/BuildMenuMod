package BuildMenu.modclass.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.config.BuildMenuConfig;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import BuildMenu.modclass.util.BuildMenuMessageUtil;
import BuildMenu.modclass.util.BuildMenuRecipeUnlockClientUtil;
import necesse.engine.GlobalData;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.registries.ItemRegistry;
import necesse.engine.registries.ObjectLayerRegistry;
import necesse.engine.registries.TileRegistry;
import necesse.engine.state.MainGame;
import necesse.engine.util.GameMath;
import necesse.engine.window.GameWindow;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.GameColor;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.gfx.ui.HUD;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.Item;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.inventory.lootTable.LootItemInterface;
import necesse.inventory.lootTable.LootTable;
import necesse.inventory.lootTable.lootItem.LootItem;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;
import necesse.level.maps.LevelObject;
import necesse.level.maps.hudManager.HudDrawElement;
import necesse.level.maps.multiTile.MultiTile;

public class BuildMenuPipetteGameTool extends BuildMenuMouseGameTool {

    private static final int AUTO_LAYER = -2;
    private static final int TILE_LAYER = -1;

    private static class Target {
        final int layerID;
        final Item item;
        final int rotation;
        final boolean locked;

        Target(int layerID, Item item, int rotation, boolean locked) {
            this.layerID = layerID;
            this.item = item;
            this.rotation = rotation;
            this.locked = locked;
        }
    }

    private final BuildingMenuForm menuForm;
    private int pickTargetLayer = AUTO_LAYER;
    private boolean pickedItem;
    private HudDrawElement hudElement;

    public BuildMenuPipetteGameTool(BuildingMenuForm menuForm) {
        super(null);
        this.menuForm = menuForm;

        this.onLeftClick(e -> {
            this.pickAtMouse();
            return true;
        }, "Pick");

        this.onKeyClick(BuildMenuControls.ROTATE.getKey(), e -> {
            Level level = this.getLevel();
            if (level != null) {
                this.cyclePickTargetLayer(level);
            }
            return true;
        }, "Cycle layer");

        this.onRightClick(e -> {
            BuildMenuToolUtil.endTools();
            return true;
        }, "Cancel");
    }

    private boolean isMouseOverForm() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return false;
        }
        return ((MainGame) GlobalData.getCurrentState()).formManager.isMouseOver(WindowManager.getWindow().mousePos());
    }

    private static String layerLabel(int layerID) {
        if (layerID == TILE_LAYER) {
            return "floor tile";
        }
        try {
            String stringID = ObjectLayerRegistry.getLayerStringID(layerID);
            if (stringID != null) {
                return stringID + " (" + layerID + ")";
            }
        } catch (RuntimeException ex) {
        }
        return String.valueOf(layerID);
    }

    private static String displayName(Item item) {
        try {
            InventoryItem inventoryItem = item.getDefaultItem(null, 1);
            return item.getDisplayName(inventoryItem);
        } catch (RuntimeException ex) {
            return item.getStringID();
        }
    }

    private static boolean isPickableItem(Item item) {
        if (item == null) {
            return false;
        }
        if (!(item instanceof ObjectItem) && !(item instanceof TileItem)) {
            return false;
        }
        return BuildingMenuForm.isMenuPlaceableItem(item);
    }

    private static boolean isLockedByProgression(Item item) {
        if (BuildMenuConfig.skipProgression) {
            return false;
        }
        return BuildMenuCraftUtil.hasAnyRecipe(item) && !BuildMenuRecipeUnlockClientUtil.hasUnlockedAnyRecipeForItem(item);
    }

    private static Item resolveObjectItem(Level level, LevelObject master) {
        Item direct = ItemRegistry.getItem(master.object.getStringID());
        if (isPickableItem(direct)) {
            return direct;
        }
        try {
            LootTable lootTable = master.object.getLootTable(level, master.layerID, master.tileX, master.tileY);
            if (lootTable != null) {
                for (LootItemInterface entry : lootTable.items) {
                    if (entry instanceof LootItem) {
                        Item dropped = ItemRegistry.getItem(((LootItem) entry).itemStringID);
                        if (isPickableItem(dropped)) {
                            return dropped;
                        }
                        break;
                    }
                }
            }
        } catch (Exception ex) {
        }
        return null;
    }

    private Target resolveObjectTarget(Level level, int layerID, int tileX, int tileY) {
        LevelObject picked = new LevelObject(level, layerID, tileX, tileY);
        if (picked.object.getID() == 0) {
            return null;
        }
        LevelObject master = picked;
        MultiTile multiTile = picked.getMultiTile();
        if (!multiTile.isMaster) {
            Optional<LevelObject> found = multiTile.getMasterLevelObject(level, layerID, tileX, tileY);
            if (found.isPresent()) {
                master = found.get();
            }
        }
        Item item = resolveObjectItem(level, master);
        if (item == null) {
            return null;
        }
        return new Target(layerID, item, ((master.rotation % 4) + 4) % 4, isLockedByProgression(item));
    }

    private Target resolveTileTarget(Level level, int tileX, int tileY) {
        GameTile tile = level.getTile(tileX, tileY);
        if (tile == null || tile.getID() == TileRegistry.emptyID) {
            return null;
        }
        Item item = ItemRegistry.getItem(tile.getStringID());
        if (!(item instanceof TileItem) || !isPickableItem(item)) {
            return null;
        }
        return new Target(TILE_LAYER, item, -1, isLockedByProgression(item));
    }

    private List<Target> collectTargets(Level level, int tileX, int tileY) {
        List<Target> targets = new ArrayList<>();
        if (!level.isTileWithinBounds(tileX, tileY)) {
            return targets;
        }
        for (int layerID : ObjectLayerRegistry.getLayerIDs()) {
            Target target = this.resolveObjectTarget(level, layerID, tileX, tileY);
            if (target != null) {
                targets.add(target);
            }
        }
        Target tileTarget = this.resolveTileTarget(level, tileX, tileY);
        if (tileTarget != null) {
            targets.add(tileTarget);
        }
        return targets;
    }

    private Target selectTarget(List<Target> targets) {
        if (targets.isEmpty()) {
            return null;
        }
        if (this.pickTargetLayer == AUTO_LAYER) {
            return targets.get(0);
        }
        for (Target target : targets) {
            if (target.layerID == this.pickTargetLayer) {
                return target;
            }
        }
        return null;
    }

    private void cyclePickTargetLayer(Level level) {
        List<Target> targets = this.collectTargets(level, this.getMouseTileX(), this.getMouseTileY());
        if (targets.isEmpty()) {
            this.pickTargetLayer = AUTO_LAYER;
            return;
        }
        int currentIndex = -1;
        for (int i = 0; i < targets.size(); ++i) {
            if (targets.get(i).layerID == this.pickTargetLayer) {
                currentIndex = i;
                break;
            }
        }
        if (currentIndex < 0 || currentIndex + 1 >= targets.size()) {
            this.pickTargetLayer = targets.get(0).layerID;
        } else {
            this.pickTargetLayer = targets.get(currentIndex + 1).layerID;
        }
    }

    private void pickAtMouse() {
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        List<Target> targets = this.collectTargets(level, this.getMouseTileX(), this.getMouseTileY());
        Target target = this.selectTarget(targets);
        if (target == null) {
            BuildMenuMessageUtil.showError(level, "Nothing to pick here.");
            return;
        }
        if (target.locked) {
            BuildMenuMessageUtil.showError(level, "Recipe for " + displayName(target.item) + " is not unlocked yet.");
            return;
        }
        InventoryItem inventoryItem = target.item.getDefaultItem(null, 1);
        if (inventoryItem == null) {
            return;
        }
        if (target.rotation >= 0) {
            this.menuForm.setLastRotation(inventoryItem, target.rotation);
        }
        this.pickedItem = true;
        BuildMenuToolUtil.endTools();
        this.menuForm.selectForPlacement(inventoryItem);
    }

    private GameTooltips describeTarget(Level level) {
        List<Target> targets = this.collectTargets(level, this.getMouseTileX(), this.getMouseTileY());
        Target target = this.selectTarget(targets);
        if (target != null) {
            ListGameTooltips list = new ListGameTooltips();
            String layerSuffix = this.pickTargetLayer == AUTO_LAYER ? "" : " on layer " + layerLabel(target.layerID);
            list.add(new StringTooltips("Pick: " + displayName(target.item) + layerSuffix));
            if (target.locked) {
                list.add(new StringTooltips("Recipe not unlocked", GameColor.RED));
            }
            return list;
        }
        if (this.pickTargetLayer != AUTO_LAYER && !targets.isEmpty()) {
            return new StringTooltips("Layer " + layerLabel(this.pickTargetLayer) + " is empty here (press R to cycle)");
        }
        return new StringTooltips("Nothing to pick here");
    }

    @Override
    public GameTooltips getTooltips() {
        Level level = this.getLevel();
        if (level == null || this.isMouseOverForm()) {
            return super.getTooltips();
        }
        ListGameTooltips list = new ListGameTooltips(this.describeTarget(level));
        GameTooltips usages = super.getTooltips();
        if (usages != null) {
            list.add(usages);
        }
        return list;
    }

    @Override
    public GameWindow.CURSOR getCursor() {
        return GameWindow.CURSOR.INTERACT;
    }

    @Override
    public void init() {
        Level level = this.getLevel();
        if (level == null) {
            BuildMenuToolUtil.endTools();
            return;
        }
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        this.hudElement = new HudDrawElement() {
            @Override
            public void addDrawables(List<SortedDrawable> list, GameCamera camera, PlayerMob perspective) {
                if (BuildMenuPipetteGameTool.this.isMouseOverForm()) {
                    return;
                }
                int tileX = GameMath.getTileCoordinate(BuildMenuPipetteGameTool.this.getMouseX());
                int tileY = GameMath.getTileCoordinate(BuildMenuPipetteGameTool.this.getMouseY());
                Target target = BuildMenuPipetteGameTool.this.selectTarget(
                        BuildMenuPipetteGameTool.this.collectTargets(level, tileX, tileY));
                boolean valid = target != null && !target.locked;
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        if (valid) {
                            Renderer.initQuadDraw(32, 32)
                                    .color(0.2f, 0.7f, 1.0f, 0.25f)
                                    .draw(camera.getTileDrawX(tileX), camera.getTileDrawY(tileY));
                        } else {
                            Renderer.initQuadDraw(32, 32)
                                    .color(1.0f, 0.2f, 0.2f, 0.2f)
                                    .draw(camera.getTileDrawX(tileX), camera.getTileDrawY(tileY));
                        }
                        HUD.tileBoundOptions(camera, tileX, tileY, tileX, tileY).draw();
                    }
                });
            }
        };
        level.hudManager.addElement(this.hudElement);
    }

    @Override
    public void isCancelled() {
        super.isCancelled();
        this.cleanup();
    }

    @Override
    public void isCleared() {
        super.isCleared();
        this.cleanup();
    }

    private void cleanup() {
        if (this.hudElement != null) {
            this.hudElement.remove();
            this.hudElement = null;
        }
        if (!this.pickedItem) {
            this.menuForm.setHidden(false);
        }
    }
}
