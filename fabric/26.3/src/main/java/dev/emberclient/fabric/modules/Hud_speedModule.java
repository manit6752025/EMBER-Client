public final class Hud_speedModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "speed " + c.getCurrentFps(), 6, 41, 0xFF4CE0D2);
    }
}
