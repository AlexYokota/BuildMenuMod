package BuildMenu.modclass.tool;

import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;
import BuildMenu.modclass.packet.PacketBuildMenuPlaceRequest;
import BuildMenu.modclass.packet.PacketBuildMenuStorageSubscribeRequest;
import BuildMenu.modclass.packet.PacketBuildMenuStorageUnsubscribeRequest;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import BuildMenu.modclass.util.BuildMenuMessageUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.localization.Localization;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.util.GameMath;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.ui.HUD;
import necesse.inventory.InventoryItem;
import necesse.inventory.InventoryRange;
import necesse.inventory.PlayerInventorySlot;
import necesse.inventory.item.placeableItem.PlaceableItem;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.inventory.item.placeableItem.tileItem.TileItem;
import necesse.level.gameObject.GameObject;
import necesse.level.gameObject.ObjectPlaceOption;
import necesse.level.maps.Level;
import necesse.level.maps.hudManager.HudDrawElement;
import necesse.engine.gameLoop.tickManager.TickManager;

public class BuildMenuPlaceGameTool extends BuildMenuMouseGameTool {

    private static final int MAX_DRAG_SIDE = 20;
    private static final int TILE_SIZE = 32;
    private static final long CRAFT_INFO_REFRESH_INTERVAL_MS = 300L;

    private static BuildMenuPlaceGameTool activeInstance;

    private final BuildingMenuForm menuForm;
    private final InventoryItem item;
    private int rotation;
    private HudDrawElement hudElement;
    private boolean dragging;
    private int dragStartTileX;
    private int dragStartTileY;
    private int dragStartMouseX;
    private int dragStartMouseY;
    private List<InventoryRange> remoteStorageRanges = new ArrayList<>();
    private boolean storageSubscriptionActive;
    private GameTooltips cachedCraftInfoTooltip;
    private long lastCraftInfoComputeTime;

    public BuildMenuPlaceGameTool(BuildingMenuForm menuForm, InventoryItem item) {
        super(null);
        this.menuForm = menuForm;
        this.item = item;
        this.rotation = menuForm.getLastRotation(item);
        activeInstance = this;

        this.onKeyEvent(-100, e -> {
            Level level = this.getLevel();
            if (level == null) {
                return true;
            }
            if (e.state) {
                this.dragging = true;
                this.dragStartTileX = GameMath.getTileCoordinate(this.getMouseX());
                this.dragStartTileY = GameMath.getTileCoordinate(this.getMouseY());
                this.dragStartMouseX = this.getMouseX();
                this.dragStartMouseY = this.getMouseY();
            } else if (this.dragging) {
                this.dragging = false;
                this.commitDrag(level);
            }
            return true;
        }, Localization.translate("ui", "buildingmenuclickplace"));

        this.onKeyClick(82, e -> {
            boolean ccw = WindowManager.getWindow().isKeyDown(340) || WindowManager.getWindow().isKeyDown(344);
            this.rotation = ((this.rotation + (ccw ? -1 : 1)) % 4 + 4) % 4;
            this.menuForm.setLastRotation(this.item, this.rotation);
            return true;
        }, Localization.translate("ui", "buildingmenuclickrotate"));

        this.onRightClick(e -> {
            BuildMenuToolUtil.endTools();
            return true;
        }, Localization.translate("ui", "buildingmenuclickcancel"));
    }

    private boolean canAttemptGenericPlaceable(Level level, PlayerMob player, int px, int py) {
        PlaceableItem placeableItem = (PlaceableItem) this.item.item;
        GNDItemMap mapContent = new GNDItemMap();
        placeableItem.setupAttackMapContent(mapContent, level, px, py, player, -1, this.item);
        Line2D placePositionLine = new Line2D.Double(px, py, px, py);
        return placeableItem.canPlace(level, px, py, player, placePositionLine, this.item, mapContent) == null;
    }

    private void commitDrag(Level level) {
        int endTileX = GameMath.getTileCoordinate(this.getMouseX());
        int endTileY = GameMath.getTileCoordinate(this.getMouseY());
        int[] bounds = BuildMenuToolUtil.clampDragBounds(
                this.dragStartTileX, this.dragStartTileY, endTileX, endTileY, MAX_DRAG_SIDE);
        int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
        boolean isSingleCellClick = (minX == maxX && minY == maxY);
        PlayerMob player = level.getClient().getPlayer();
        boolean noCrafting = this.menuForm.isNoCrafting();

        List<InventoryRange> ranges = new ArrayList<>();
        ranges.add(new InventoryRange(player.getInv().main));
        ranges.add(new InventoryRange(player.getInv().cloud));
        ranges.addAll(this.remoteStorageRanges);

        boolean outOfResourcesShown = false;

        for (int tx = minX; tx <= maxX; ++tx) {
            for (int ty = minY; ty <= maxY; ++ty) {
                int px, py;
                if (isSingleCellClick) {
                    px = this.dragStartMouseX;
                    py = this.dragStartMouseY;
                } else {
                    px = tx * TILE_SIZE + TILE_SIZE / 2;
                    py = ty * TILE_SIZE + TILE_SIZE / 2;
                }
                boolean canAttempt;
                if (this.item.item instanceof ObjectItem) {
                    ObjectPlaceOption po = BuildMenuPlacementUtil.pickPreviewOption(
                            (ObjectItem) this.item.item, level, px, py, this.item, player, this.rotation);
                    canAttempt = po != null;
                } else if (this.item.item instanceof TileItem) {
                    TileItem tileItem = (TileItem) this.item.item;
                    canAttempt = BuildMenuTilePlacementUtil.canPlaceIgnoringRange(tileItem, level, px, py, player, this.item) == null;
                } else if (this.item.item instanceof PlaceableItem) {
                    canAttempt = this.canAttemptGenericPlaceable(level, player, px, py);
                } else {
                    canAttempt = false;
                }
                if (!canAttempt) {
                    continue;
                }
                if (!BuildMenuCraftUtil.canDeductOneUnit(level, player, this.item.item, ranges, noCrafting)) {
                    if (!outOfResourcesShown) {
                        outOfResourcesShown = true;
                        BuildMenuMessageUtil.showError(level, "Not enough materials to place " + this.item.item.getDisplayName(null) + ".");
                    }
                    return;
                }
                long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
                PacketBuildMenuPlaceRequest placePacket = new PacketBuildMenuPlaceRequest(
                        requestID, level, this.item.item.getStringID(), px, py, this.rotation, noCrafting);
                level.getClient().network.sendPacket(placePacket);
                BuildMenuReliabilityClientUtil.trackRequest(requestID,
                        () -> level.getClient().network.sendPacket(placePacket),
                        () -> BuildMenuMessageUtil.showError(level, "Failed to place object - the server did not respond. Please try again."));
            }
        }
    }

    @Override
    public void init() {
        Level level = this.getLevel();
        if (level == null) {
            BuildMenuToolUtil.endTools();
            return;
        }
        this.requestStorageSubscription();
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        this.hudElement = new HudDrawElement() {
            @Override
            public void addDrawables(List<SortedDrawable> list, GameCamera camera, PlayerMob perspective) {
                Level drawLevel = this.getLevel();
                int mouseX = BuildMenuPlaceGameTool.this.getMouseX();
                int mouseY = BuildMenuPlaceGameTool.this.getMouseY();
                boolean isDragging = BuildMenuPlaceGameTool.this.dragging;
                int dragStartTileX = BuildMenuPlaceGameTool.this.dragStartTileX;
                int dragStartTileY = BuildMenuPlaceGameTool.this.dragStartTileY;
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        if (isDragging) {
                            int endTileX = GameMath.getTileCoordinate(mouseX);
                            int endTileY = GameMath.getTileCoordinate(mouseY);
                            int[] bounds = BuildMenuToolUtil.clampDragBounds(
                                    dragStartTileX, dragStartTileY, endTileX, endTileY, MAX_DRAG_SIDE);
                            int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
                            Renderer.initQuadDraw((maxX - minX + 1) * TILE_SIZE, (maxY - minY + 1) * TILE_SIZE)
                                    .color(0.0f, 1.0f, 0.0f, 0.2f)
                                    .draw(camera.getTileDrawX(minX), camera.getTileDrawY(minY));
                            HUD.tileBoundOptions(camera, minX, minY, maxX, maxY).draw();
                            return;
                        }
                        if (BuildMenuPlaceGameTool.this.item.item instanceof ObjectItem) {
                            ObjectItem objectItem = (ObjectItem) BuildMenuPlaceGameTool.this.item.item;
                            ObjectPlaceOption po = BuildMenuPlacementUtil.pickPreviewOption(
                                    objectItem, drawLevel, mouseX, mouseY, BuildMenuPlaceGameTool.this.item, perspective, BuildMenuPlaceGameTool.this.rotation);
                            if (po == null) {
                                return;
                            }
                            String error = po.object.canPlace(drawLevel, 0, po.tileX, po.tileY, po.rotation, true, false);
                            if (error == null) {
                                po.object.drawMultiTilePreview(drawLevel, po.tileX, po.tileY, po.rotation, 0.5f, perspective, camera);
                            } else {
                                po.object.getMultiTile(po.rotation).streamObjects(po.tileX, po.tileY).forEach(c -> {
                                    String tileError = ((GameObject) c.value).canPlace(drawLevel, 0, c.tileX, c.tileY, po.rotation, true, false);
                                    ((GameObject) c.value).drawFailedPreview(drawLevel, c.tileX, c.tileY, po.rotation, 0.5f, tileError, perspective, camera);
                                });
                            }
                        } else if (BuildMenuPlaceGameTool.this.item.item instanceof TileItem) {
                            TileItem tileItem = (TileItem) BuildMenuPlaceGameTool.this.item.item;
                            int tileX = GameMath.getTileCoordinate(mouseX);
                            int tileY = GameMath.getTileCoordinate(mouseY);
                            String tileError = BuildMenuTilePlacementUtil.canPlaceIgnoringRange(
                                    tileItem, drawLevel, mouseX, mouseY, perspective, BuildMenuPlaceGameTool.this.item);
                            tileItem.getTile().drawPreview(drawLevel, tileX, tileY, 0.5f, perspective, camera);
                            if (tileError != null) {
                                Renderer.initQuadDraw(TILE_SIZE, TILE_SIZE)
                                        .color(1.0f, 0.0f, 0.0f, 0.35f)
                                        .draw(camera.getTileDrawX(tileX), camera.getTileDrawY(tileY));
                            }
                        } else if (BuildMenuPlaceGameTool.this.item.item instanceof PlaceableItem) {
                            PlaceableItem placeableItem = (PlaceableItem) BuildMenuPlaceGameTool.this.item.item;
                            placeableItem.drawPlacePreview(drawLevel, mouseX, mouseY, camera, perspective,
                                    BuildMenuPlaceGameTool.this.item, (PlayerInventorySlot) null);
                            if (!BuildMenuPlaceGameTool.this.canAttemptGenericPlaceable(drawLevel, perspective, mouseX, mouseY)) {
                                int tileX = GameMath.getTileCoordinate(mouseX);
                                int tileY = GameMath.getTileCoordinate(mouseY);
                                Renderer.initQuadDraw(TILE_SIZE, TILE_SIZE)
                                        .color(1.0f, 0.0f, 0.0f, 0.35f)
                                        .draw(camera.getTileDrawX(tileX), camera.getTileDrawY(tileY));
                            }
                        }
                    }
                });
            }
        };
        level.hudManager.addElement(this.hudElement);
    }

    @Override
    public GameTooltips getTooltips() {
        if (this.dragging) {
            GameTooltips sizeTooltip = BuildMenuToolUtil.createDragSizeTooltip(
                    this.dragStartTileX, this.dragStartTileY, this.getMouseX(), this.getMouseY(), MAX_DRAG_SIDE);
            if (sizeTooltip != null) {
                return sizeTooltip;
            }
        }
        ListGameTooltips list = new ListGameTooltips(super.getTooltips());
        Level level = this.getLevel();
        if (level == null) {
            return list;
        }
        PlayerMob player = level.getClient().getPlayer();
        if (player == null) {
            return list;
        }
        long now = System.currentTimeMillis();
        if (this.cachedCraftInfoTooltip == null || now - this.lastCraftInfoComputeTime >= CRAFT_INFO_REFRESH_INTERVAL_MS) {
            this.lastCraftInfoComputeTime = now;
            List<InventoryRange> ranges = new ArrayList<>();
            ranges.add(new InventoryRange(player.getInv().main));
            ranges.add(new InventoryRange(player.getInv().cloud));
            ranges.addAll(this.remoteStorageRanges);
            boolean noCrafting = this.menuForm.isNoCrafting();
            int owned = BuildMenuCraftUtil.countAvailable(level, player, this.item.item, ranges);
            int craftable = BuildMenuCraftUtil.computeCraftableAmount(level, player, this.item.item, ranges, noCrafting);
            this.cachedCraftInfoTooltip = BuildMenuCraftUtil.buildOwnedCraftableTooltip(owned, craftable);
        }
        list.add(this.cachedCraftInfoTooltip);
        return list;
    }

    private void requestStorageSubscription() {
        if (!this.menuForm.isUseSettlementStorage()) {
            return;
        }
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        PlayerMob player = level.getClient().getPlayer();
        if (player == null) {
            return;
        }
        this.storageSubscriptionActive = true;
        level.getClient().network.sendPacket(new PacketBuildMenuStorageSubscribeRequest(
                level, player.getTileX(), player.getTileY()));
    }

    private void cancelStorageSubscription() {
        if (!this.storageSubscriptionActive) {
            return;
        }
        this.storageSubscriptionActive = false;
        this.remoteStorageRanges = new ArrayList<>();
        Level level = this.getLevel();
        if (level != null) {
            level.getClient().network.sendPacket(new PacketBuildMenuStorageUnsubscribeRequest());
        }
    }

    public static void onStorageSnapshot(List<InventoryRange> storageRanges) {
        if (activeInstance != null) {
            activeInstance.remoteStorageRanges = storageRanges;
        }
    }

    @Override
    public void isCancelled() {
        super.isCancelled();
        this.dragging = false;
        this.cleanup();
    }

    @Override
    public void isCleared() {
        super.isCleared();
        this.dragging = false;
        this.cleanup();
    }

    private void cleanup() {
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        this.cancelStorageSubscription();
        if (activeInstance == this) {
            activeInstance = null;
        }
        this.menuForm.setHidden(false);
        this.menuForm.requestStorageSubscription();
    }
}