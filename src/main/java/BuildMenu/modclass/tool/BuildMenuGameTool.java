package BuildMenu.modclass.tool;

import necesse.engine.GlobalData;
import necesse.engine.gameTool.GameTool;
import necesse.engine.input.InputEvent;
import necesse.engine.network.server.ServerClient;
import necesse.engine.state.MainGame;
import necesse.engine.window.WindowManager;
import necesse.gfx.gameTooltips.GameTooltips;
import necesse.gfx.gameTooltips.StringTooltips;
import necesse.level.maps.Level;

public abstract class BuildMenuGameTool implements GameTool {

    public final String name;

    public BuildMenuGameTool(String name) {
        this.name = name;
    }

    public abstract void init();

    public abstract boolean inputEvent(InputEvent event);

    public void isCancelled() {
    }

    public void isCleared() {
    }

    public GameTooltips getTooltips() {
        return this.name == null ? null : new StringTooltips(this.name);
    }

    public Level getLevel() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return null;
        }
        return ((MainGame) GlobalData.getCurrentState()).getClient().getLevel();
    }

    public Level getServerLevel() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return null;
        }
        if (((MainGame) GlobalData.getCurrentState()).getClient().getLocalServer() == null) {
            return null;
        }
        ServerClient sClient = ((MainGame) GlobalData.getCurrentState()).getClient().getLocalServer().getLocalServerClient();
        return ((MainGame) GlobalData.getCurrentState()).getClient().getLocalServer().world.getLevel(sClient.getLevelIdentifier());
    }

    public int getMouseX() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return 0;
        }
        return WindowManager.getWindow().mousePos().sceneX + ((MainGame) GlobalData.getCurrentState()).getCamera().getX();
    }

    public int getMouseY() {
        if (!(GlobalData.getCurrentState() instanceof MainGame)) {
            return 0;
        }
        return WindowManager.getWindow().mousePos().sceneY + ((MainGame) GlobalData.getCurrentState()).getCamera().getY();
    }
}