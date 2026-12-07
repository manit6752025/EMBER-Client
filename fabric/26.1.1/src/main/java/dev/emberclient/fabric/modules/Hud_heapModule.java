public final class Hud_heapModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "heap " + c.getCurrentFps(), 6, 56, 0xFF4CE0D2);
    }
}
