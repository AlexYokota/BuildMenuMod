package BuildMenu.modclass.tool;

import java.awt.Point;
import java.util.List;
import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.packet.PacketBuildMenuMoveCancelRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveCommitRequest;
import BuildMenu.modclass.packet.PacketBuildMenuMoveDragPickupRequest;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.util.BuildMenuMessageUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.Localization;
import necesse.engine.util.GameMath;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.texture.TextureDrawOptionsEnd;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.ui.HUD;
import necesse.level.maps.Level;
import necesse.level.maps.hudManager.HudDrawElement;
import necesse.level.maps.presets.PresetMirrorException;
import necesse.level.maps.presets.PresetRotateException;
import necesse.level.maps.presets.PresetRotation;

public class BuildMenuMoveGameTool extends BuildMenuMouseGameTool {

    private static final int MAX_DRAG_SIDE = 20;
    private static final int TILE_SIZE = 32;

    private static BuildMenuMoveGameTool activeInstance;

    private final BuildingMenuForm menuForm;
    private boolean carrying;
    private boolean dragging;
    private boolean awaitingCommitAck;
    private int dragStartTileX;
    private int dragStartTileY;
    private BuildMenuBlueprintPreset heldPreset;
    private HudDrawElement hudElement;

    public BuildMenuMoveGameTool(BuildingMenuForm menuForm) {
        super("Move Object");
        this.menuForm = menuForm;
        activeInstance = this;

        this.onKeyEvent(-100, e -> {
            Level level = this.getLevel();
            if (level == null) {
                return true;
            }
            if (!this.carrying) {
                if (e.state) {
                    this.dragging = true;
                    this.dragStartTileX = GameMath.getTileCoordinate(this.getMouseX());
                    this.dragStartTileY = GameMath.getTileCoordinate(this.getMouseY());
                } else if (this.dragging) {
                    this.dragging = false;
                    int endTileX = GameMath.getTileCoordinate(this.getMouseX());
                    int endTileY = GameMath.getTileCoordinate(this.getMouseY());
                    level.getClient().network.sendPacket(new PacketBuildMenuMoveDragPickupRequest(
                            level, this.dragStartTileX, this.dragStartTileY, endTileX, endTileY));
                    this.carrying = true;
                }
            } else if (!e.state && this.heldPreset != null && !this.awaitingCommitAck) {
                Point placeTile = this.getPlaceTile(this.heldPreset);
                long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
                PacketBuildMenuMoveCommitRequest commitPacket = new PacketBuildMenuMoveCommitRequest(
                        requestID, level, placeTile.x, placeTile.y, this.heldPreset.getScript());
                level.getClient().network.sendPacket(commitPacket);
                this.awaitingCommitAck = true;
                BuildMenuReliabilityClientUtil.trackRequest(requestID,
                        () -> level.getClient().network.sendPacket(commitPacket),
                        extra -> {
                            this.awaitingCommitAck = false;
                            BuildMenuToolUtil.endTools();
                        },
                        () -> {
                            level.getClient().chat.addMessage("[BuildMenu] Failed to move blueprint - restoring original position.");
                            this.awaitingCommitAck = false;
                            BuildMenuToolUtil.endTools();
                        });
            }
            return true;
        }, Localization.translate("ui", "buildingmenumoveclickpick"));

        this.onKeyClick(BuildMenuControls.ROTATE.getKey(), e -> {
            if (this.heldPreset == null) {
                return true;
            }
            boolean ccw = WindowManager.getWindow().isKeyDown(340) || WindowManager.getWindow().isKeyDown(344);
            try {
                this.heldPreset = new BuildMenuBlueprintPreset(this.heldPreset.rotate(ccw ? PresetRotation.ANTI_CLOCKWISE : PresetRotation.CLOCKWISE));
            } catch (PresetRotateException ex) {
                Level level = this.getLevel();
                if (level != null) {
                    BuildMenuMessageUtil.showError(level, "Some of the objects being moved can't be rotated.");
                }
            }
            return true;
        }, Localization.translate("ui", "buildingmenuclickrotate"));

        this.onKeyClick(BuildMenuControls.MIRROR_X.getKey(), e -> {
            if (this.heldPreset == null) {
                return true;
            }
            try {
                this.heldPreset = new BuildMenuBlueprintPreset(this.heldPreset.mirrorX());
            } catch (PresetMirrorException ex) {
                Level level = this.getLevel();
                if (level != null) {
                    BuildMenuMessageUtil.showError(level, "Some of the objects being moved can't be mirrored.");
                }
            }
            return true;
        }, Localization.translate("ui", "buildingmenumoveclickmirrorx"));

        this.onKeyClick(BuildMenuControls.MIRROR_Y.getKey(), e -> {
            if (this.heldPreset == null) {
                return true;
            }
            try {
                this.heldPreset = new BuildMenuBlueprintPreset(this.heldPreset.mirrorY());
            } catch (PresetMirrorException ex) {
                Level level = this.getLevel();
                if (level != null) {
                    BuildMenuMessageUtil.showError(level, "Some of the objects being moved can't be mirrored.");
                }
            }
            return true;
        }, Localization.translate("ui", "buildingmenumoveclickmirrory"));

        this.onRightClick(e -> {
            if (this.awaitingCommitAck) {
                return true;
            }
            BuildMenuToolUtil.endTools();
            return true;
        }, Localization.translate("ui", "buildingmenumoveclickcancel"));
    }

    public static void onDragPickupResponse(String script) {
        if (activeInstance == null) {
            return;
        }
        if (script == null || script.isEmpty()) {
            if (activeInstance.carrying) {
                BuildMenuToolUtil.endTools();
            }
            return;
        }
        try {
            activeInstance.heldPreset = new BuildMenuBlueprintPreset(script);
        } catch (Exception ex) {
            activeInstance.heldPreset = null;
            BuildMenuToolUtil.endTools();
        }
    }

    public Point getPlaceTile(BuildMenuBlueprintPreset preset) {
        return new Point(
                (this.getMouseX() - preset.width * TILE_SIZE / 2 + 16) / TILE_SIZE,
                (this.getMouseY() - preset.height * TILE_SIZE / 2 + 16) / TILE_SIZE);
    }

    @Override
    public void init() {
        if (this.getLevel() == null) {
            BuildMenuToolUtil.endTools();
            return;
        }
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        this.hudElement = new HudDrawElement() {
            @Override
            public void addDrawables(List<SortedDrawable> list, GameCamera camera, PlayerMob perspective) {
                Level drawLevel = this.getLevel();
                int mouseX = BuildMenuMoveGameTool.this.getMouseX();
                int mouseY = BuildMenuMoveGameTool.this.getMouseY();
                boolean isCarrying = BuildMenuMoveGameTool.this.carrying;
                boolean isDragging = BuildMenuMoveGameTool.this.dragging;
                int dragStartTileX = BuildMenuMoveGameTool.this.dragStartTileX;
                int dragStartTileY = BuildMenuMoveGameTool.this.dragStartTileY;
                BuildMenuBlueprintPreset preset = BuildMenuMoveGameTool.this.heldPreset;
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        if (!isCarrying) {
                            if (!isDragging) {
                                return;
                            }
                            int endTileX = GameMath.getTileCoordinate(mouseX);
                            int endTileY = GameMath.getTileCoordinate(mouseY);
                            int[] bounds = BuildMenuToolUtil.clampDragBounds(
                                    dragStartTileX, dragStartTileY, endTileX, endTileY, MAX_DRAG_SIDE);
                            int minX = bounds[0], minY = bounds[1], maxX = bounds[2], maxY = bounds[3];
                            Renderer.initQuadDraw((maxX - minX + 1) * TILE_SIZE, (maxY - minY + 1) * TILE_SIZE)
                                    .color(0.0f, 0.5f, 1.0f, 0.2f)
                                    .draw(camera.getTileDrawX(minX), camera.getTileDrawY(minY));
                            HUD.tileBoundOptions(camera, minX, minY, maxX, maxY).draw();
                            return;
                        }
                        if (preset == null) {
                            return;
                        }
                        Point placeTile = BuildMenuMoveGameTool.this.getPlaceTile(preset);
                        TextureDrawOptionsEnd canApplyOptions = preset.canApplyToLevel(drawLevel, placeTile.x, placeTile.y)
                                ? null
                                : Renderer.initQuadDraw(preset.width * TILE_SIZE, preset.height * TILE_SIZE)
                                        .color(1.0f, 0.0f, 0.0f, 0.5f)
                                        .pos(camera.getTileDrawX(placeTile.x), camera.getTileDrawY(placeTile.y));
                        preset.drawPlacePreview(drawLevel, placeTile.x, placeTile.y, perspective, camera);
                        if (canApplyOptions != null) {
                            canApplyOptions.draw();
                        }
                    }
                });
            }
        };
        this.getLevel().hudManager.addElement(this.hudElement);
    }

    @Override
    public GameTooltips getTooltips() {
        if (!this.carrying && this.dragging) {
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
        }
        if (activeInstance == this) {
            activeInstance = null;
        }
        Level level = this.getLevel();
        if (level != null) {
            level.getClient().network.sendPacket(new PacketBuildMenuMoveCancelRequest());
        }
        this.menuForm.setHidden(false);
    }
}