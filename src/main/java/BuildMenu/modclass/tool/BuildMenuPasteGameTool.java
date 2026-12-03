package BuildMenu.modclass.tool;

import BuildMenu.modclass.BuildMenuControls;
import BuildMenu.modclass.blueprint.BuildMenuBlueprintPreset;
import BuildMenu.modclass.packet.PacketBuildMenuApplyBlueprint;
import BuildMenu.modclass.packet.PacketBuildMenuStorageSubscribeRequest;
import BuildMenu.modclass.packet.PacketBuildMenuStorageUnsubscribeRequest;
import BuildMenu.modclass.ui.BuildingMenuForm;
import BuildMenu.modclass.ui.BuildMenuBlueprintForm;
import BuildMenu.modclass.util.BuildMenuCraftUtil;
import BuildMenu.modclass.util.BuildMenuMessageUtil;
import BuildMenu.modclass.util.BuildMenuReliabilityClientUtil;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import necesse.engine.GlobalData;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.Localization;
import necesse.engine.state.MainGame;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.texture.TextureDrawOptionsEnd;
import necesse.gfx.drawables.SortedDrawable;
import necesse.gfx.forms.presets.sidebar.SidebarComponent;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.inventory.InventoryRange;
import necesse.level.maps.Level;
import necesse.level.maps.hudManager.HudDrawElement;
import necesse.level.maps.presets.Preset;
import necesse.level.maps.presets.PresetMirrorException;
import necesse.level.maps.presets.PresetRotateException;
import necesse.level.maps.presets.PresetRotation;

public class BuildMenuPasteGameTool extends BuildMenuMouseGameTool {

    private static final long CRAFT_INFO_REFRESH_INTERVAL_MS = 300L;

    private static BuildMenuPasteGameTool activeInstance;

    private HudDrawElement hudElement;
    private final int blueprintID;
    private final String originalScript;
    private final boolean restoreBuildMenu;
    private BuildMenuBlueprintPreset originalPreset;
    private BuildMenuBlueprintPreset blueprintPreset;
    private BuildMenuPasteFilterSidebarForm filterForm;
    private List<InventoryRange> remoteStorageRanges = new ArrayList<>();
    private boolean storageSubscriptionActive;
    private ArrayList<String> cachedMissingItems;
    private long lastCraftInfoComputeTime;

    public BuildMenuPasteGameTool(int blueprintID, String script, boolean restoreBuildMenu) {
        super(Localization.translate("title", "mjblueprintpastetitle"));
        this.blueprintID = blueprintID;
        this.originalScript = script;
        this.restoreBuildMenu = restoreBuildMenu;
        activeInstance = this;

        this.onLeftClick(e -> {
            Level level = this.getLevel();
            if (level == null || this.blueprintPreset == null) {
                return true;
            }
            PlayerMob player = level.getClient().getPlayer();
            Point placeTile = this.getPlaceTile(this.blueprintPreset);
            List<InventoryRange> ranges = new ArrayList<>();
            ranges.add(new InventoryRange(player.getInv().main));
            ranges.add(new InventoryRange(player.getInv().cloud));
            ranges.addAll(this.remoteStorageRanges);
            boolean noCrafting = BuildMenuPasteGameTool.isNoCrafting();
            BuildMenuCraftUtil.BlueprintCraftPlan plan = this.blueprintPreset.recipe.planCraft(level, player, ranges, noCrafting);
            if (!plan.isAffordable()) {
                StringBuilder message = new StringBuilder("Missing materials: ");
                for (int i = 0; i < plan.missingDescriptions.size(); ++i) {
                    if (i > 0) {
                        message.append(", ");
                    }
                    message.append(plan.missingDescriptions.get(i));
                }
                BuildMenuMessageUtil.showError(level, message.toString());
                return true;
            }
            boolean replaceFullSquare = this.filterForm != null && this.filterForm.shouldReplaceFullSquare();
            boolean dropNaturalTiles = this.filterForm != null && this.filterForm.shouldDropNaturalTiles();
            long requestID = BuildMenuReliabilityClientUtil.nextRequestID();
            PacketBuildMenuApplyBlueprint applyPacket = new PacketBuildMenuApplyBlueprint(
                    requestID, level, placeTile.x, placeTile.y, replaceFullSquare, dropNaturalTiles, noCrafting,
                    this.blueprintPreset.getScript());
            level.getClient().network.sendPacket(applyPacket);
            BuildMenuReliabilityClientUtil.trackRequest(requestID,
                    () -> level.getClient().network.sendPacket(applyPacket),
                    () -> BuildMenuMessageUtil.showError(level, "Failed to paste blueprint - the server did not respond. Please try again."));
            return true;
        }, Localization.translate("ui", "mjclickpaste"));

        this.onKeyClick(BuildMenuControls.ROTATE.getKey(), e -> {
            if (this.blueprintPreset == null) {
                return true;
            }
            try {
                Preset rotated = this.blueprintPreset.rotate(PresetRotation.CLOCKWISE);
                this.blueprintPreset = new BuildMenuBlueprintPreset(rotated);
            } catch (PresetRotateException ex) {
                Level level = this.getLevel();
                if (level != null) {
                    BuildMenuMessageUtil.showError(level,
                            "Some objects in this blueprint can't be rotated. Check 'Ignore Non-Rotatable Objects' to rotate anyway.");
                }
            }
            return true;
        }, "Rotate");

        this.onKeyClick(BuildMenuControls.MIRROR_X.getKey(), e -> {
            if (this.blueprintPreset == null) {
                return true;
            }
            try {
                this.blueprintPreset = new BuildMenuBlueprintPreset(this.blueprintPreset.mirrorX());
            } catch (PresetMirrorException ex) {
            }
            return true;
        }, "Mirror horizontally");

        this.onKeyClick(BuildMenuControls.MIRROR_Y.getKey(), e -> {
            if (this.blueprintPreset == null) {
                return true;
            }
            try {
                this.blueprintPreset = new BuildMenuBlueprintPreset(this.blueprintPreset.mirrorY());
            } catch (PresetMirrorException ex) {
            }
            return true;
        }, "Mirror vertically");

        this.onRightClick(e -> {
            BuildMenuToolUtil.endTools();
            return true;
        }, Localization.translate("ui", "mjclickclose"));
    }

    private static boolean isNoCrafting() {
        BuildingMenuForm menuForm = BuildingMenuForm.getActiveInstance();
        return menuForm != null && menuForm.isNoCrafting();
    }

    private static boolean shouldUseSettlementStorage() {
        BuildingMenuForm menuForm = BuildingMenuForm.getActiveInstance();
        return menuForm == null || menuForm.isUseSettlementStorage();
    }

    private void onIgnoreNonRotatableToggled() {
        if (this.originalPreset == null) {
            return;
        }
        boolean checked = this.filterForm != null && this.filterForm.shouldIgnoreNonRotatable();
        if (checked) {
            BuildMenuBlueprintPreset working = this.blueprintPreset != null
                    ? new BuildMenuBlueprintPreset((Preset) this.blueprintPreset)
                    : new BuildMenuBlueprintPreset((Preset) this.originalPreset);
            int excluded = working.excludeRotationLockedObjects();
            this.blueprintPreset = working;
            Level level = this.getLevel();
            if (level != null && excluded > 0) {
                BuildMenuMessageUtil.showInfo(level, "Excluded " + excluded
                        + " non-rotatable object(s) - they won't be placed while this is checked.");
            }
        } else {
            this.blueprintPreset = this.originalPreset;
        }
    }

    private void requestStorageSubscription() {
        if (!BuildMenuPasteGameTool.shouldUseSettlementStorage()) {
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
    public void init() {
        try {
            this.originalPreset = new BuildMenuBlueprintPreset(this.originalScript);
            if (!this.originalPreset.hasContent()) {
                this.originalPreset = null;
            }
        } catch (Exception ex) {
            this.originalPreset = null;
        }
        if (this.originalPreset == null) {
            BuildMenuToolUtil.endTools();
            return;
        }
        this.blueprintPreset = this.originalPreset;
        this.requestStorageSubscription();
        if (this.hudElement != null) {
            this.hudElement.remove();
        }
        if (this.filterForm != null) {
            this.filterForm.invalidate();
        }
        if (GlobalData.getCurrentState() instanceof MainGame) {
            this.filterForm = new BuildMenuPasteFilterSidebarForm(
                    Localization.translate("title", "mjblueprintpastetitle"));
            this.filterForm.setOnIgnoreNonRotatableChanged(this::onIgnoreNonRotatableToggled);
            ((MainGame) GlobalData.getCurrentState()).formManager.addSidebar(
                    (SidebarComponent) this.filterForm);
        }
        this.hudElement = new HudDrawElement() {
            @Override
            public void addDrawables(List<SortedDrawable> list, GameCamera camera, PlayerMob perspective) {
                BuildMenuBlueprintPreset preset = BuildMenuPasteGameTool.this.blueprintPreset;
                if (preset == null) {
                    return;
                }
                Point placeTile = BuildMenuPasteGameTool.this.getPlaceTile(preset);
                Level drawLevel = this.getLevel();
                TextureDrawOptionsEnd canApplyOptions = preset.canApplyToLevel(drawLevel, placeTile.x, placeTile.y)
                        ? null
                        : Renderer.initQuadDraw(preset.width * 32, preset.height * 32)
                                .color(1.0f, 0.0f, 0.0f, 0.5f)
                                .pos(camera.getTileDrawX(placeTile.x), camera.getTileDrawY(placeTile.y));
                list.add(new SortedDrawable() {
                    @Override
                    public int getPriority() {
                        return Integer.MIN_VALUE;
                    }

                    @Override
                    public void draw(TickManager tickManager) {
                        preset.drawPlacePreview(drawLevel, placeTile.x, placeTile.y, perspective, camera);
                        if (canApplyOptions != null) {
                            canApplyOptions.draw();
                        }
                    }
                });
            }
        };
        Level level = this.getLevel();
        if (level != null) {
            level.hudManager.addElement(this.hudElement);
        }
    }

    public Point getPlaceTile(Preset preset) {
        return new Point(
                (this.getMouseX() - preset.width * 32 / 2 + 16) / 32,
                (this.getMouseY() - preset.height * 32 / 2 + 16) / 32);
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
        if (this.filterForm != null) {
            this.filterForm.invalidate();
            this.filterForm = null;
        }
        this.cancelStorageSubscription();
        if (activeInstance == this) {
            activeInstance = null;
        }
        if (this.restoreBuildMenu) {
            BuildingMenuForm menuForm = BuildingMenuForm.getActiveInstance();
            if (menuForm != null) {
                menuForm.setHidden(false);
                menuForm.requestStorageSubscription();
            }
        }
        BuildMenuBlueprintForm.openAndSelect(this.blueprintID);
    }

    @Override
    public GameTooltips getTooltips() {
        Level level = this.getLevel();
        if (this.blueprintPreset == null || level == null) {
            return super.getTooltips();
        }
        long now = System.currentTimeMillis();
        if (this.cachedMissingItems == null || now - this.lastCraftInfoComputeTime >= CRAFT_INFO_REFRESH_INTERVAL_MS) {
            this.lastCraftInfoComputeTime = now;
            PlayerMob player = level.getClient().getPlayer();
            List<InventoryRange> ranges = new ArrayList<>();
            ranges.add(new InventoryRange(player.getInv().main));
            ranges.add(new InventoryRange(player.getInv().cloud));
            ranges.addAll(this.remoteStorageRanges);
            boolean noCrafting = BuildMenuPasteGameTool.isNoCrafting();
            BuildMenuCraftUtil.BlueprintCraftPlan plan = this.blueprintPreset.recipe.planCraft(level, player, ranges, noCrafting);
            this.cachedMissingItems = plan.missingDescriptions;
        }
        ListGameTooltips list = new ListGameTooltips(super.getTooltips());
        if (!this.cachedMissingItems.isEmpty()) {
            list.add(new StringTooltips(Localization.translate("misc", "mjmissingitems", "list", "")));
            this.cachedMissingItems.forEach(item -> list.add(new StringTooltips(item)));
        }
        return list;
    }
}