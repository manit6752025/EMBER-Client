public final class Hud_healthModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "health " + c.getCurrentFps(), 6, 98, 0xFF4CE0D2);
    }
}
