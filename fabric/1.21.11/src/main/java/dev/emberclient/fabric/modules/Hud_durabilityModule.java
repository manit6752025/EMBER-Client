public final class Hud_durabilityModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "durability " + c.getCurrentFps(), 6, 118, 0xFF4CE0D2);
    }
}
