package BuildMenu.modclass.ui;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.Collections;
import java.util.List;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.input.InputEvent;
import necesse.engine.input.controller.ControllerEvent;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormComponent;
import necesse.gfx.forms.controller.ControllerFocus;
import necesse.gfx.forms.controller.ControllerNavigationHandler;
import necesse.gfx.forms.position.FormFixedPosition;
import necesse.gfx.forms.position.FormPosition;
import necesse.gfx.forms.position.FormPositionContainer;
import necesse.gfx.gameTexture.GameTexture;

public class BuildMenuBlueprintPreviewComponent extends FormComponent implements FormPositionContainer {

    private FormPosition position;
    private final int width;
    private final int height;
    private GameTexture texture;

    public BuildMenuBlueprintPreviewComponent(int x, int y, int width, int height) {
        this.position = new FormFixedPosition(x, y);
        this.width = width;
        this.height = height;
    }

    public void setTexture(GameTexture texture) {
        this.texture = texture;
    }

    @Override
    public void handleInputEvent(InputEvent event, TickManager tickManager, PlayerMob perspective) {
    }

    @Override
    public void addNextControllerFocus(List<ControllerFocus> list, int currentXOffset, int currentYOffset,
                                        ControllerNavigationHandler customNavigationHandler, Rectangle area, boolean draw) {
    }

    @Override
    public void handleControllerEvent(ControllerEvent event, TickManager tickManager, PlayerMob perspective) {
    }

    @Override
    public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
        if (this.texture == null) {
            return;
        }
        int texWidth = this.texture.getWidth();
        int texHeight = this.texture.getHeight();
        if (texWidth <= 0 || texHeight <= 0) {
            return;
        }
        float scale = Math.min((float) this.width / (float) texWidth, (float) this.height / (float) texHeight);
        if (scale > 1.0f) {
            scale = 1.0f;
        }
        int drawWidth = Math.max(1, Math.round(texWidth * scale));
        int drawHeight = Math.max(1, Math.round(texHeight * scale));
        int drawX = this.getX() + (this.width - drawWidth) / 2;
        int drawY = this.getY() + (this.height - drawHeight) / 2;
        this.texture.initDraw().size(drawWidth, drawHeight).color(Color.WHITE).draw(drawX, drawY);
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