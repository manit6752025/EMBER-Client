public final class Hud_tps5Module extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "tps5 " + c.getCurrentFps(), 6, 119, 0xFF4CE0D2);
    }
}
