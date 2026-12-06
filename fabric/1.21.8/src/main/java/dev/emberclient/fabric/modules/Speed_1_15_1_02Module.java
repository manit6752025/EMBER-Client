public final class Speed_1_15_1_02Module extends Module {
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 1.15, 1.0, 3.0));
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.player.isOnGround()) return;
        var v = c.player.getVelocity();
        if (v.horizontalLength() < 0.01) return;
        c.player.setVelocity(v.x * speed.value(), v.y * 1.02, v.z * speed.value());
    }
}
