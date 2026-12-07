public final class Hud_coordsModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "coords " + c.getCurrentFps(), 6, 147, 0xFF4CE0D2);
    }
}
