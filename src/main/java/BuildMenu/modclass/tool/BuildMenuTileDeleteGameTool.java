package BuildMenu.modclass.tool;

import java.util.List;
import BuildMenu.modclass.packet.PacketBuildMenuTileDeleteRequest;
import BuildMenu.modclass.ui.BuildingMenuForm;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.Localization;
import necesse.engine.registries.TileRegistry;
import necesse.engine.util.GameMath;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.ui.HUD;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;
import necesse.level.maps.hudManager.HudDrawElement;

public class BuildMenuTileDeleteGameTool extends BuildMenuMouseGameTool {

    private static final int MAX_DRAG_SIDE = 20;

    private final BuildingMenuForm menuForm;
    private boolean dragging;
    private int dragStartTileX;
    private int dragStartTileY;
    private HudDrawElement hudElement;

    public BuildMenuTileDeleteGameTool(BuildingMenuForm menuForm) {
        super(Localization.translate("title", "buildingmenutiledeletetooltitle"));
        this.menuForm = menuForm;

        this.onKeyEvent(-100, e -> {
            Level level = this.getLevel();
            if (level == null) {
                return true;
            }
            if (e.state) {
                this.dragging = true;
                this.dragStartTileX = GameMath.getTileCoordinate(this.getMouseX());
                this.dragStartTileY = GameMath.getTileCoordinate(this.getMouseY());
            } else if (this.dragging) {
                this.dragging = false;
                int endTileX = GameMath.getTileCoordinate(this.getMouseX());
                int endTileY = GameMath.getTileCoordinate(this.getMouseY());
                int[] bounds = BuildMenuToolUtil.clampDragBounds(
                        this.dragStartTileX, this.dragStartTileY, endTileX, endTileY, MAX_DRAG_SIDE);
                int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
                for (int tx = minX; tx <= maxX; ++tx) {
                    for (int ty = minY; ty <= maxY; ++ty) {
                        if (!level.tileLayer.isPlayerPlaced(tx, ty)) {
                            continue;
                        }
                        GameTile tile = level.getTile(tx, ty);
                        if (tile.getID() == TileRegistry.emptyID) {
                            continue;
                        }
                        level.getClient().network.sendPacket(new PacketBuildMenuTileDeleteRequest(level, tx, ty));
                    }
                }
            }
            return true;
        }, Localization.translate("ui", "buildingmenutiledeleteclickdelete"));

        this.onRightClick(e -> {
            BuildMenuToolUtil.endTools();
            return true;
        }, Localization.translate("ui", "buildingmenutiledeleteclickcancel"));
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
                if (!BuildMenuTileDeleteGameTool.this.dragging) {
                    return;
                }
                int endTileX = GameMath.getTileCoordinate(BuildMenuTileDeleteGameTool.this.getMouseX());
                int endTileY = GameMath.getTileCoordinate(BuildMenuTileDeleteGameTool.this.getMouseY());
                int[] bounds = BuildMenuToolUtil.clampDragBounds(
                        BuildMenuTileDeleteGameTool.this.dragStartTileX, BuildMenuTileDeleteGameTool.this.dragStartTileY,
                        endTileX, endTileY, MAX_DRAG_SIDE);
                int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        Renderer.initQuadDraw((maxX - minX + 1) * 32, (maxY - minY + 1) * 32)
                                .color(1.0f, 0.5f, 0.0f, 0.2f)
                                .draw(camera.getTileDrawX(minX), camera.getTileDrawY(minY));
                        HUD.tileBoundOptions(camera, minX, minY, maxX, maxY).draw();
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
        return super.getTooltips();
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
        this.menuForm.setHidden(false);
    }
}