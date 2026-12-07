public final class Hud_yawModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "yaw " + c.getCurrentFps(), 6, 30, 0xFF4CE0D2);
    }
}
