package BuildMenu.modclass.blueprint;

import java.nio.ByteBuffer;
import java.util.Base64;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.Renderer;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.gameTexture.GameFrameBuffer;
import necesse.gfx.gameTexture.GameTexture;
import necesse.level.maps.Level;

public class BuildMenuBlueprintScreenshot {

    private static final int MAX_THUMBNAIL_DIMENSION = 400;

    public static String capture(Level level, PlayerMob perspective, int tileStartX, int tileStartY, int tileEndX, int tileEndY) {
        try {
            int levelX = tileStartX * 32;
            int levelY = tileStartY * 32;
            int width = (tileEndX - tileStartX + 1) * 32;
            int height = (tileEndY - tileStartY + 1) * 32;

            GameCamera captureCamera = new GameCamera(levelX, levelY, width, height);
            GameFrameBuffer frameBuffer = Renderer.getNewFrameBuffer(width, height);
            ByteBuffer pixels;
            boolean wasComplete;
            try {
                wasComplete = frameBuffer.isComplete();
                level.runGLContextRunnables();
                Renderer.renderLevelToBuffer(frameBuffer, level, perspective, captureCamera, null);
                pixels = Renderer.readColorBufferFromFrameBuffer(frameBuffer, true);
            } finally {
                frameBuffer.dispose();
            }

            if (!wasComplete) {
                return "";
            }

            if (BuildMenuBlueprintScreenshot.isFullyTransparent(pixels, width, height)) {
                return "";
            }

            GameTexture captured = new GameTexture("blueprintPreviewCapture", pixels, width, height);

            int targetWidth = width;
            int targetHeight = height;
            if (Math.max(width, height) > MAX_THUMBNAIL_DIMENSION) {
                float scale = (float) MAX_THUMBNAIL_DIMENSION / (float) Math.max(width, height);
                targetWidth = Math.max(1, Math.round(width * scale));
                targetHeight = Math.max(1, Math.round(height * scale));
            }
            GameTexture thumbnail = captured.resize(targetWidth, targetHeight);
            byte[] pngBytes = thumbnail.encodeTextureToPNGBytes();
            return Base64.getEncoder().encodeToString(pngBytes);
        } catch (Exception ex) {
            return "";
        }
    }

    private static boolean isFullyTransparent(ByteBuffer pixels, int width, int height) {
        int total = width * height;
        pixels.position(0);
        for (int i = 0; i < total; ++i) {
            int alpha = pixels.get(i * 4 + 3) & 0xFF;
            if (alpha != 0) {
                return false;
            }
        }
        return true;
    }
}