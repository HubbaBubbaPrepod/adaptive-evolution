package dev.adaptiveevolution.behavior;

public final class FoxGoal extends AnimalBehavior {
    public FoxGoal(net.minecraft.world.entity.Mob mob) {
        super(mob);
    }

    @Override
    public boolean onThreat(Encounter e) {
        return seek(e, 10, 1, 1.35, pos ->
                e.world().getBlockState(pos).is(net.minecraft.tags.BlockTags.LEAVES) || sheltered(e, pos));
    }

    @Override
    public boolean onWeapon(Encounter e) {
        return onThreat(e);
    }

    @Override
    public boolean onWitness(Encounter e) {
        return impulse(e,e.away(),.38,.07);
    }

    @Override
    public boolean onTactic(Encounter e) {
        return impulse(e,e.side(),.36,.28);
    }
}
