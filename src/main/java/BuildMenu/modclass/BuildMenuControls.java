package BuildMenu.modclass;

import necesse.engine.input.Control;
import necesse.engine.localization.message.StaticMessage;

public class BuildMenuControls {

    public static Control OPEN_BUILD_MENU;
    public static Control OPEN_BLUEPRINT_MENU;
    public static Control ROTATE;
    public static Control MIRROR_X;
    public static Control MIRROR_Y;

    public static void register() {
        OPEN_BUILD_MENU = Control.addModControl(new Control(71, "buildmenuopen", new StaticMessage("Open Build Menu")));
        OPEN_BLUEPRINT_MENU = Control.addModControl(new Control(72, "buildmenublueprintsopen", new StaticMessage("Open Blueprints")));
        ROTATE = Control.addModControl(new Control(82, "buildmenurotate", new StaticMessage("Rotate")));
        MIRROR_X = Control.addModControl(new Control(84, "buildmenumirrorx", new StaticMessage("Mirror Horizontally")));
        MIRROR_Y = Control.addModControl(new Control(89, "buildmenumirrory", new StaticMessage("Mirror Vertically")));
    }
}