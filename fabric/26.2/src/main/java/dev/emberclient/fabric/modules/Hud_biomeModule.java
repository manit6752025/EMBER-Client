public final class Hud_biomeModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "biome " + c.getCurrentFps(), 6, 122, 0xFF4CE0D2);
    }
}
