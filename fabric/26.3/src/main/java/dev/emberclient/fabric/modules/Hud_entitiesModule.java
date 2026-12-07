public final class Hud_entitiesModule extends Module {
    public void render(DrawContext ctx) {
        var c = MinecraftClient.getInstance();
        if (c.player == null) return;
        ctx.drawTextWithShadow(c.textRenderer, "entities " + c.getCurrentFps(), 6, 159, 0xFF4CE0D2);
    }
}
