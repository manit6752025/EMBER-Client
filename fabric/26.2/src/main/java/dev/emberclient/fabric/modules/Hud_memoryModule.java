public final class Hud_memoryModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "memory " + c.getCurrentFps(), 6, 142, 0xFF4CE0D2);
    }
}
