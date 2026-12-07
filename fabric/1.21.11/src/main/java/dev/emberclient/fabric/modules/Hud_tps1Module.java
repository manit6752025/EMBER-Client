public final class Hud_tps1Module extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "tps1 " + c.getCurrentFps(), 6, 89, 0xFF4CE0D2);
    }
}
