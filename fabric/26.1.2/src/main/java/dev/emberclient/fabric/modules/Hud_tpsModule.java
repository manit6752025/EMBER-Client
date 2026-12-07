public final class Hud_tpsModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "tps " + c.getCurrentFps(), 6, 163, 0xFF4CE0D2);
    }
}
