public final class Hud_chunkModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "chunk " + c.getCurrentFps(), 6, 166, 0xFF4CE0D2);
    }
}
