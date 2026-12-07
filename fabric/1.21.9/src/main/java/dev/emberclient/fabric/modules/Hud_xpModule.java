public final class Hud_xpModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "xp " + c.getCurrentFps(), 6, 40, 0xFF4CE0D2);
    }
}
