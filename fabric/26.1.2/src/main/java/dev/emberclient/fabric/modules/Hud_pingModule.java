public final class Hud_pingModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "ping " + c.getCurrentFps(), 6, 175, 0xFF4CE0D2);
    }
}
