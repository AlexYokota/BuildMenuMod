package BuildMenu.modclass.ui;

import java.awt.Color;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.ui.ButtonColor;

public class BuildMenuBlueprintListButton extends FormTextButton {

    private static final Color SELECTED_COLOR = new Color(155, 155, 155);

    private boolean selected;

    public BuildMenuBlueprintListButton(String text, int x, int y, int width, FormInputSize size, ButtonColor color) {
        super(text, x, y, width, size, color);
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public Color getDrawColor() {
        if (this.selected) {
            return SELECTED_COLOR;
        }
        return super.getDrawColor();
    }
}