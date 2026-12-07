public final class Hud_latencyModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "latency " + c.getCurrentFps(), 6, 10, 0xFF4CE0D2);
    }
}
