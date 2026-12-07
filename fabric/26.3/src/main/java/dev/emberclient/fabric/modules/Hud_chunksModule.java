public final class Hud_chunksModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "chunks " + c.getCurrentFps(), 6, 39, 0xFF4CE0D2);
    }
}
