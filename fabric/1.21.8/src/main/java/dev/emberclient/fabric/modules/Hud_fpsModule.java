public final class Hud_fpsModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "fps " + c.getCurrentFps(), 6, 27, 0xFF4CE0D2);
    }
}
