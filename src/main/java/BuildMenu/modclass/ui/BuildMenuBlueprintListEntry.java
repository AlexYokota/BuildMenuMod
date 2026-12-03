package BuildMenu.modclass.ui;

import java.awt.Rectangle;
import java.util.Collections;
import java.util.List;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;
import necesse.gfx.forms.position.FormFixedPosition;
import necesse.gfx.forms.position.FormPosition;
import necesse.gfx.forms.position.FormPositionContainer;

public class BuildMenuBlueprintListEntry extends FormComponent implements FormPositionContainer {

    private FormPosition position;
    private final int width;
    private final int height;
    private boolean isHovering;
    public boolean isSelected;
    private final Runnable onSelected;

    public BuildMenuBlueprintListEntry(int x, int y, int width, int height, boolean selected, Runnable onSelected) {
        this.position = new FormFixedPosition(x, y);
        this.width = width;
        this.height = height;
        this.isSelected = selected;
        this.onSelected = onSelected;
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
                this.onSelected.run();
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
        float a;
        if (this.isSelected) {
            a = 0.28f;
        } else if (this.isHovering) {
            a = 0.14f;
        } else {
            a = 0.0f;
        }
        if (a > 0.0f) {
            Renderer.initQuadDraw(this.width, this.height).color(1.0f, 1.0f, 1.0f, a).draw(this.getX(), this.getY());
        }
    }

    @Override
    public List<Rectangle> getHitboxes() {
        return Collections.singletonList(new Rectangle(this.getX(), this.getY(), this.width, this.height));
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