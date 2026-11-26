package dev.adaptiveevolution.behavior;

public final class OcelotGoal extends AnimalBehavior {
    public OcelotGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 9, 2, 1.45, pos ->
                e.world().getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.LEAVES));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.41,.10);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side().add(e.away().scale(.2)),.35,.24);
    }
}
