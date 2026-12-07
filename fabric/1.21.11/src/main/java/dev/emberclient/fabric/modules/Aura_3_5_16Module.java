public final class Aura_3_5_16Module extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 3.5, 2.0, 6.0));
    public final Setting<Double> speed = add(Setting.number("speed", "Rotation", 16, 2.0, 45.0));
    private long next;
    @Override public void onTick() {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        if (System.currentTimeMillis() < next) return;
        LivingEntity t = c.world.getEntitiesByClass(LivingEntity.class, c.player.getBoundingBox().expand(range.value()),
                e -> e != c.player && e.isAlive()).stream()
                .min(Comparator.comparingDouble(c.player::squaredDistanceTo)).orElse(null);
        if (t == null || c.player.getAttackCooldownProgress(0.5f) < 1f) return;
        RotationManager.mode = RotationMode.GCD_SAFE;
        RotationManager.stepDegrees = speed.value();
        var eye = c.player.getEyePos();
        float[] a = Rotations.to(eye, Rotations.closestPoint(eye, t));
        RotationManager.setTarget(a[0], a[1]);
        RotationManager.applyNow(c.player);
        c.interactionManager.attackEntity(c.player, t);
        c.player.swingHand(Hand.MAIN_HAND);
        next = System.currentTimeMillis() + 80;
    }
}
