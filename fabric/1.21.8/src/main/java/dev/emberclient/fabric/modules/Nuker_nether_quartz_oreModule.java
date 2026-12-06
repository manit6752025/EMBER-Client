public final class Nuker_nether_quartz_oreModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 4.0, 1.0, 6.0));
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null || c.interactionManager == null) return;
        BlockPos o = c.player.getBlockPos();
        int r = range.value().intValue();
        for (BlockPos p : BlockPos.iterate(o.add(-r, -1, -r), o.add(r, 2, r))) {
            if (!Registries.BLOCK.getId(c.world.getBlockState(p).getBlock()).getPath().contains("nether_quartz_ore")) continue;
            c.interactionManager.updateBlockBreakingProgress(p, Direction.UP);
            c.player.swingHand(Hand.MAIN_HAND);
            return;
        }
    }
}
