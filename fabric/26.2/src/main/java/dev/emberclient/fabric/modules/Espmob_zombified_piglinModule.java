public final class Espmob_zombified_piglinModule extends Module {
    public final Setting<Double> range = add(Setting.number("range", "Range", 48.0, 8.0, 128.0));
    public void render(MatrixStack m, VertexConsumerProvider cp, float d) {
        var c = MinecraftClient.getInstance();
        if (c.player == null || c.world == null) return;
        var type = Registries.ENTITY_TYPE.get(Identifier.of("minecraft", "zombified_piglin"));
        var buf = cp.getBuffer(RenderLayer.getLines());
        for (Entity e : c.world.getEntitiesByClass(Entity.class,
                c.player.getBoundingBox().expand(range.value()), x -> x.isAlive() && x.getType() == type)) {
            VertexRendering.drawBox(m, buf, e.getBoundingBox(), 0.45f, 0.65f, 0.98f, 0.8f);
        }
    }
}
