package joshxviii.plantz.neoforge.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import joshxviii.plantz.platform.neoforge.PazPlatformImpl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    @Shadow @Final Level level;

    @WrapOperation(method = "setBlockEntity", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object plantz$onBlockEntityLoad(Map<Object, Object> blockEntities, Object pos, Object blockEntity, Operation<Object> original) {
        Object removed = original.call(blockEntities, pos, blockEntity);
        if (blockEntity != removed && this.level instanceof ServerLevel serverLevel) {
            PazPlatformImpl.fireBlockEntityLoad((BlockEntity) blockEntity, serverLevel);
        }
        return removed;
    }
}
