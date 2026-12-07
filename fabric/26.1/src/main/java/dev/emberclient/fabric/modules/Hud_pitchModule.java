public final class Hud_pitchModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "pitch " + c.getCurrentFps(), 6, 120, 0xFF4CE0D2);
    }
}
