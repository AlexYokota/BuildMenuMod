package BuildMenu.modclass.util;

import java.awt.Color;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.level.maps.Level;

public class BuildMenuMessageUtil {

    private static final float DEFAULT_SECONDS = 3.0f;
    private static final Color ERROR_COLOR = Color.RED;
    private static final Color INFO_COLOR = Color.WHITE;

    public static void showError(Level level, String text) {
        BuildMenuMessageUtil.showError(level, new StaticMessage(text));
    }

    public static void showError(Level level, GameMessage message) {
        BuildMenuMessageUtil.show(level, message, ERROR_COLOR, DEFAULT_SECONDS);
    }

    public static void showInfo(Level level, String text) {
        BuildMenuMessageUtil.showInfo(level, new StaticMessage(text));
    }

    public static void showInfo(Level level, GameMessage message) {
        BuildMenuMessageUtil.show(level, message, INFO_COLOR, DEFAULT_SECONDS);
    }

    public static void show(Level level, GameMessage message, Color color, float seconds) {
        if (level == null || level.getClient() == null) {
            return;
        }
        level.getClient().setMessage(message, color, seconds);
    }
}