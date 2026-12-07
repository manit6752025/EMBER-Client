public final class Hud_directionModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "direction " + c.getCurrentFps(), 6, 73, 0xFF4CE0D2);
    }
}
