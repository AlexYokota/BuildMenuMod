package BuildMenu.modclass.blueprint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import necesse.engine.registries.ObjectRegistry;
import necesse.engine.registries.TileRegistry;
import necesse.inventory.recipe.Ingredient;
import necesse.level.gameTile.LiquidTile;
import necesse.level.maps.Level;
import necesse.level.maps.presets.Preset;
import necesse.level.maps.presets.PresetRotation;
import necesse.level.maps.multiTile.MultiTile;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.inventory.lootTable.LootItemInterface;
import necesse.inventory.lootTable.LootTable;
import necesse.inventory.lootTable.lootItem.LootItem;
import necesse.level.gameObject.GameObject;
import necesse.level.gameTile.GameTile;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.Item;

public class BuildMenuBlueprintPreset extends Preset {
    public BuildMenuBlueprintRecipe recipe;

    public BuildMenuBlueprintPreset(String script) {
        super(script);
        this.replaces();
        this.calculateIngredients();
        this.markPastedObjectsAsPlayerPlaced();
        this.markPastedTilesAsPlayerPlaced();
    }

    public BuildMenuBlueprintPreset(int width, int height) {
        super(width, height);
        this.markPastedObjectsAsPlayerPlaced();
        this.markPastedTilesAsPlayerPlaced();
    }

    public BuildMenuBlueprintPreset(Preset from) {
        super(from.width, from.height);
        this.tiles = (int[]) from.tiles.clone();

        this.objects = new int[from.objects.length][];
        for (int i = 0; i < from.objects.length; i++) {
            this.objects[i] = (int[]) from.objects[i].clone();
        }
        this.objectRotations = new byte[from.objectRotations.length][];
        for (int i = 0; i < from.objectRotations.length; i++) {
            this.objectRotations[i] = (byte[]) from.objectRotations[i].clone();
        }

        this.wires = (byte[]) from.wires.clone();
        this.objectEntities.putAll(from.objectEntities);
        this.logicGates.putAll(from.logicGates);
        this.applyPredicates.addAll(from.applyPredicates);
        this.customPreApplies.addAll(from.customPreApplies);
        this.customApplies.addAll(from.customApplies);
        this.tileApplyListeners.addAll(from.tileApplyListeners);
        this.objectApplyListeners.addAll(from.objectApplyListeners);
        this.wireApplyListeners.addAll(from.wireApplyListeners);
        this.replaces();
        this.calculateIngredients();
    }

    private void markPastedObjectsAsPlayerPlaced() {
        this.onObjectApply((level, layer, tileX, tileY, object, objectRotation, blackboard) -> {
            if (object > 0) {
                level.objectLayer.setIsPlayerPlaced(layer, tileX, tileY, true);
            }
        });
    }


    private void markPastedTilesAsPlayerPlaced() {
        this.onTileApply((level, tileX, tileY, tile, blackboard) -> {
            level.tileLayer.setIsPlayerPlaced(tileX, tileY, true);
        });
    }

    public static BuildMenuBlueprintPreset copyFromLevel(Level level, int x, int y, int width, int height) {
        BuildMenuBlueprintPreset preset = new BuildMenuBlueprintPreset(width, height);
        preset.copyFromLevel(level, x, y);
        return preset;
    }

    private static final Map<String, String> INGREDIENT_ID_OVERRIDES = new HashMap<>();
    static {
        INGREDIENT_ID_OVERRIDES.put("walltorch", "torch"); // confirmed via debug log
    }

    private static String resolveViaLootTable(GameObject obj) {
        try {

            LootTable lootTable = obj.getLootTable(null, 0, 0, 0);
            if (lootTable != null) {
                for (LootItemInterface entry : lootTable.items) {
                    if (entry instanceof LootItem) {
                        return ((LootItem) entry).itemStringID;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String resolveIngredientStringID(GameObject obj) {
        String resolved;

        String override = INGREDIENT_ID_OVERRIDES.get(obj.getStringID());
        String viaLootTable = override == null ? resolveViaLootTable(obj) : null;

        if (override != null) {
            resolved = override;
        } else if (viaLootTable != null) {
            resolved = viaLootTable;
        } else {
            ObjectItem objectItem = obj.getObjectItem();
            if (objectItem != null) {
                resolved = objectItem.getStringID();
            } else {
                resolved = obj.getStringID();
            }
        }

        return resolved;
    }

    public void calculateIngredients() {
        this.recipe = new BuildMenuBlueprintRecipe();

        boolean needsWater = false;
        for (int id2 : Arrays.stream(this.tiles).distinct().filter(i -> i != -1).toArray()) {
            if (id2 == TileRegistry.waterID) {
                needsWater = true;
                continue;
            }
            this.recipe.addIngredient(new Ingredient(TileRegistry.getTile(id2).getStringID(),
                    Arrays.stream(this.tiles).filter(i -> i == id2).boxed().toArray().length));
        }
        this.recipe.requiresInfiniteWaterBucket = needsWater;

        Map<String, Integer> ingredientCounts = new HashMap<>();
        for (int[] layerObjects : this.objects) {
            for (int id2 : Arrays.stream(layerObjects).distinct()
                    .filter(i -> i > 0)
                    .filter(id -> ObjectRegistry.getObject(id).isMultiTileMaster())
                    .toArray()) {
                GameObject obj = ObjectRegistry.getObject(id2);
                String ingredientStringID = resolveIngredientStringID(obj);
                int count = (int) Arrays.stream(layerObjects).filter(i -> i == id2).count();
                ingredientCounts.merge(ingredientStringID, count, Integer::sum);
            }
        }
        for (Map.Entry<String, Integer> entry : ingredientCounts.entrySet()) {
            this.recipe.addIngredient(new Ingredient(entry.getKey(), entry.getValue()));
        }
    }

    public int excludeRotationLockedObjects() {
        int excludedMasters = 0;
        for (int layer = 0; layer < this.objects.length; ++layer) {
            int[] layerObjects = this.objects[layer];
            byte[] layerRotations = this.objectRotations[layer];
            for (int x = 0; x < this.width; ++x) {
                for (int y = 0; y < this.height; ++y) {
                    int objectID = Preset.getInt(layerObjects, this.width, x, y);
                    if (objectID <= 0) {
                        continue;
                    }
                    GameObject obj = ObjectRegistry.getObject(objectID);
                    if (obj == null) {
                        continue;
                    }
                    byte objectRotation = Preset.getByte(layerRotations, this.width, x, y);
                    MultiTile multiTile = obj.getMultiTile(objectRotation);
                    if (multiTile.getPresetRotationOffset(PresetRotation.CLOCKWISE) != null) {
                        continue;
                    }
                    if (multiTile.isMaster) {
                        ++excludedMasters;
                    }
                    Preset.setInt(layerObjects, this.width, x, y, -1);
                }
            }
        }
        if (excludedMasters > 0) {
            this.calculateIngredients();
        }
        return excludedMasters;
    }


    public void stripLiquidTiles() {
        for (int i = 0; i < this.tiles.length; ++i) {
            int tile = this.tiles[i];
            if (tile <= -1) {
                continue;
            }
            if (TileRegistry.getTile(tile) instanceof LiquidTile) {
                this.tiles[i] = -1;
            }
        }
    }

    public void replaces() {
        this.replaceTile(TileRegistry.emptyID, -1);
        this.normalizeObjectLayers();
        this.replaceSeeds();
    }

    public void replaceSeeds() {

        int[] mainLayerObjects = this.objects[0];
        for (int i = 0; i < mainLayerObjects.length; ++i) {
            if (mainLayerObjects[i] <= -1) {
                continue;
            }
            String IDString = ObjectRegistry.getObject(mainLayerObjects[i]).getStringID();
            for (int j = 100; j >= 1; --j) {
                IDString = IDString.replace("seed" + j, "seed");
            }
            mainLayerObjects[i] = ObjectRegistry.getObjectID(IDString);
        }
    }

    public void stripNaturalTerrainTiles() {
        for (int i = 0; i < this.tiles.length; ++i) {
            if (this.tiles[i] <= -1) {
                continue;
            }
            GameTile tile = TileRegistry.getTile(this.tiles[i]);
            if (!tile.terrainSplatting || tile.isFloor) {
                continue;
            }
            this.tiles[i] = -1;
        }
    }

    private void normalizeObjectLayers() {
        for (int[] layerObjects : this.objects) {
            for (int i = 0; i < layerObjects.length; ++i) {
                int object = layerObjects[i];
                if (object <= -1 || ObjectRegistry.getObject(object).isGrass) {
                    layerObjects[i] = 0;
                }
            }
        }
    }

    public void replaceObject(String oldObjectID, String newObjectID) {
        this.replaceObject(ObjectRegistry.getObjectID(oldObjectID), ObjectRegistry.getObjectID(newObjectID), -1);
    }

    public void replaceObject(int oldObject, int newObject) {
        this.replaceObject(oldObject, newObject, -1);
    }

    public void replaceObject(int oldObject, int newObject, int newRotation) {

        int[] mainLayerObjects = this.objects[0];
        byte[] mainLayerRotations = this.objectRotations[0];
        for (int i = 0; i < mainLayerObjects.length; ++i) {
            if (mainLayerObjects[i] != oldObject) continue;
            mainLayerObjects[i] = newObject;
            if (newRotation == -1) continue;
            mainLayerRotations[i] = (byte) newRotation;
        }
    }

    public boolean canApplyToLevel(Level level, int tileX, int tileY) {
        return true;
    }

    public static class PastePreparation {
        public final BuildMenuBlueprintPreset effectivePreset;
        public final HashMap<Item, Integer> drops;

        public PastePreparation(BuildMenuBlueprintPreset effectivePreset, HashMap<Item, Integer> drops) {
            this.effectivePreset = effectivePreset;
            this.drops = drops;
        }
    }

    public PastePreparation prepareForPaste(Level level, int levelX, int levelY, boolean replaceFullSquare, boolean dropNaturalTiles) {
        BuildMenuBlueprintPreset effective = new BuildMenuBlueprintPreset((Preset) this);
        HashMap<Item, Integer> drops = new HashMap<>();

        for (int x = 0; x < this.width; ++x) {
            int tileX = levelX + x;
            for (int y = 0; y < this.height; ++y) {
                int tileY = levelY + y;
                if (!level.isTileWithinBounds(tileX, tileY)) {
                    continue;
                }

                int presetTile = Preset.getInt(this.tiles, this.width, x, y);
                boolean hasAnyContent = presetTile != -1;
                if (!hasAnyContent) {
                    for (int[] layerObjects : this.objects) {
                        if (Preset.getInt(layerObjects, this.width, x, y) > 0) {
                            hasAnyContent = true;
                            break;
                        }
                    }
                }

                if (presetTile != -1) {
                    int currentTileID = level.getTileID(tileX, tileY);
                    if (currentTileID != presetTile) {
                        GameTile currentTile = level.getTile(tileX, tileY);
                        boolean natural = currentTile.terrainSplatting && !currentTile.isFloor;
                        if (!natural || dropNaturalTiles) {
                            addDrops(drops, currentTile.getDroppedItems(level, tileX, tileY));
                        }
                    }
                } else if (!hasAnyContent && replaceFullSquare) {
                    GameTile currentTile = level.getTile(tileX, tileY);
                    boolean natural = currentTile.terrainSplatting && !currentTile.isFloor;
                    if (!natural) {
                        addDrops(drops, currentTile.getDroppedItems(level, tileX, tileY));
                        level.setTile(tileX, tileY, currentTile.getDestroyedTile());
                    }
                }

                for (int layer = 0; layer < effective.objects.length; ++layer) {
                    int presetObject = Preset.getInt(this.objects[layer], this.width, x, y);
                    boolean willWrite = presetObject > 0 || replaceFullSquare;

                    if (!willWrite) {
                        if (presetObject == 0) {
                            effective.objects[layer][x + y * effective.width] = -1;
                        }
                        continue;
                    }

                    GameObject existing = level.getObject(layer, tileX, tileY);
                    if (existing == null || existing.getID() <= 0 || existing.getID() == presetObject) {
                        continue;
                    }

                    addDrops(drops, existing.getCombinedDroppedItems(level, layer, tileX, tileY, "buildmenublueprintreplace"));
                    if (layer == 0) {
                        ObjectEntity objectEntity = level.entityManager.getObjectEntity(tileX, tileY);
                        if (objectEntity != null) {
                            objectEntity.remove();
                        }
                    }
                }
            }
        }

        return new PastePreparation(effective, drops);
    }

    private static void addDrops(HashMap<Item, Integer> drops, ArrayList<InventoryItem> items) {
        for (InventoryItem item : items) {
            if (item == null || item.item == null) {
                continue;
            }
            drops.merge(item.item, item.getAmount(), Integer::sum);
        }
    }

    public boolean hasContent() {
        for (int tile : this.tiles) {
            if (tile != -1) {
                return true;
            }
        }
        for (int[] layerObjects : this.objects) {
            for (int object : layerObjects) {
                if (object > 0) {
                    return true;
                }
            }
        }
        return this.recipe.requiresInfiniteWaterBucket;
    }
}