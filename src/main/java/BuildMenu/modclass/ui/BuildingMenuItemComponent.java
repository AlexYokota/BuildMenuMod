package BuildMenu.modclass.ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.Control;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.engine.util.GameBlackboard;
import necesse.engine.window.WindowManager;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.GameBackground;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;
import necesse.gfx.forms.position.FormFixedPosition;
import necesse.gfx.forms.position.FormPosition;
import necesse.gfx.forms.position.FormPositionContainer;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.GameTooltipManager;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.gfx.gameTooltips.TooltipLocation;
import necesse.gfx.ui.HoverStateTextures;
import necesse.inventory.InventoryItem;

public class BuildingMenuItemComponent extends FormComponent implements FormPositionContainer {

    private FormPosition position;
    public final InventoryItem item;
    private final Consumer<InventoryItem> onSelected;
    private boolean isHovering;
    private boolean canCraft = true;
    private java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider;
    private java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider;

    public void setCanCraft(boolean canCraft) {
        this.canCraft = canCraft;
    }

    public void setCostTooltipProvider(java.util.function.Function<necesse.inventory.item.Item, necesse.gfx.gameTooltips.GameTooltips> costTooltipProvider) {
        this.costTooltipProvider = costTooltipProvider;
    }

    public void setOwnedCountProvider(java.util.function.Function<necesse.inventory.item.Item, Integer> ownedCountProvider) {
        this.ownedCountProvider = ownedCountProvider;
    }

    public BuildingMenuItemComponent(InventoryItem item, int x, int y, Consumer<InventoryItem> onSelected) {
        this.item = item;
        this.onSelected = onSelected;
        this.position = new FormFixedPosition(x, y);
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) {
        if (event.isMouseMoveEvent()) {
            this.isHovering = this.isMouseOver(event);
            if (this.isHovering) {
                event.useMove();
            }
        }
        if (event.isUsed() || !this.isMouseOver(event)) {
            return;
        }
        if (event.state && event.getID() == -100) {
            if (this.onSelected != null) {
                this.onSelected.accept(this.item);
            }
            event.use();
        }
    }

    @Override
    public void addNextControllerFocus(List<ControllerFocus> list, int currentXOffset, int currentYOffset,
                                        ControllerNavigationHandler customNavigationHandler, Rectangle area, boolean draw) {
        ControllerFocus.add(list, area, this, this.getBoundingBox(), currentXOffset, currentYOffset,
                this.controllerInitialFocusPriority, customNavigationHandler);
    }

    @Override
    public void handleControllerEvent(ControllerEvent event, TickManager tickManager, PlayerMob perspective) {
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        boolean hovering = this.isHovering;
        Color color = this.getInterfaceStyle().activeElementColor;
        if (hovering) {
            color = this.getInterfaceStyle().highlightElementColor;
        }
        if (!this.canCraft) {
            color = new Color((int) (color.getRed()), (int) (color.getGreen() * 0.35f), (int) (color.getBlue() * 0.35f), color.getAlpha());
        }
        HoverStateTextures variantTexture = this.getInterfaceStyle().inventoryslot_small;
        GameTexture slotTexture = hovering ? variantTexture.highlighted : variantTexture.active;
        slotTexture.initDraw().color(color).draw(this.getX(), this.getY());
        this.item.draw(perspective, this.getX(), this.getY());
        if (hovering && !WindowManager.getWindow().isKeyDown(-100) && !WindowManager.getWindow().isKeyDown(-99)) {
            ListGameTooltips tooltips = new ListGameTooltips();
            tooltips.add(this.item.getTooltip(perspective, new GameBlackboard()));
            if (this.ownedCountProvider != null) {
                int owned = this.ownedCountProvider.apply(this.item.item);
                tooltips.add(BuildMenu.modclass.util.BuildMenuCraftUtil.buildOwnedCountTooltip(owned));
            }
            necesse.gfx.gameTooltips.GameTooltips costTooltip = this.costTooltipProvider != null
                    ? this.costTooltipProvider.apply(this.item.item)
                    : null;
            if (costTooltip != null) {
                tooltips.add(costTooltip);
            } else if (!this.canCraft) {
                tooltips.add("Insufficient materials to build");
            }
            GameTooltipManager.addTooltip(tooltips, GameBackground.getItemTooltipBackground(), TooltipLocation.FORM_FOCUS);
        }
    }

    @Override
    public List<Rectangle> getHitboxes() {
        return Collections.singletonList(new Rectangle(this.getX(), this.getY(), 32, 32));
    }

    @Override
    public FormPosition getPosition() {
        return this.position;
    }

    @Override
    public void setPosition(FormPosition position) {
        this.position = position;
    }
}