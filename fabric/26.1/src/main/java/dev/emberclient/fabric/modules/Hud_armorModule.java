public final class Hud_armorModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "armor " + c.getCurrentFps(), 6, 64, 0xFF4CE0D2);
    }
}
