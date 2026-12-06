public final class Hud_uptimeModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "uptime " + c.getCurrentFps(), 6, 30, 0xFF4CE0D2);
    }
}
