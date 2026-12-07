public final class Hud_handModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "hand " + c.getCurrentFps(), 6, 36, 0xFF4CE0D2);
    }
}
