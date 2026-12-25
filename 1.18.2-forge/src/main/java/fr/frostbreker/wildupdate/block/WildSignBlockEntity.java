package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class WildSignBlockEntity extends SignBlockEntity {
    public WildSignBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return ModBlockEntities.SIGN.get();
    }

    /** The game takes the shape of collisions, which a sign does not have: then it may vanish when the player looks along an axis. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition);
    }
}
