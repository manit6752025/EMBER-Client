public final class Hud_dimensionModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "dimension " + c.getCurrentFps(), 6, 38, 0xFF4CE0D2);
    }
}
