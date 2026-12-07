public final class Hud_sessionModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "session " + c.getCurrentFps(), 6, 183, 0xFF4CE0D2);
    }
}
