public final class Hud_hungerModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "hunger " + c.getCurrentFps(), 6, 7, 0xFF4CE0D2);
    }
}
