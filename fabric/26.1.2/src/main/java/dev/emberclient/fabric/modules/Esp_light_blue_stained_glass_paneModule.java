public final class Esp_light_blue_stained_glass_paneModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 48.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var block = Registries.BLOCK.get(Identifier.of("minecraft", "light_blue_stained_glass_pane"));
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -12, -r), o.add(r, 12, r))) {
            if (!c.world.getBlockState(p).isOf(block)) continue;
            VertexRendering.drawBox(m, buf, new Box(p), 0.45f, 0.65f, 0.98f, 0.7f);
        }
    }
}
