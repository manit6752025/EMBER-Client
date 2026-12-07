public final class Find_terracottaModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 24.0, 4.0, 64.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var buf = cp.getBuffer(RenderLayer.getLines());
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -10, -r), o.add(r, 10, r))) {
            if (!Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath().contains("terracotta")) continue;
            VertexRendering.drawBox(m, buf, new Box(p), 0.95f, 0.72f, 0.32f, 0.6f);
        }
    }
}
