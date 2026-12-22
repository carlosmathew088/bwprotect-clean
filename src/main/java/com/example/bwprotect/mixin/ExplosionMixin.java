package com.example.bwprotect.mixin;

import com.example.bwprotect.BlockProtectionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Iterator;
import java.util.List;

@Mixin(Explosion.class)
public abstract class ExplosionMixin {

    @Shadow
    private List<BlockPos> affectedBlocks;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void bwprotect$filterAffectedBlocks(boolean particles, CallbackInfo ci) {
        if (!BlockProtectionManager.isEnabled() || this.affectedBlocks == null) {
            return;
        }

        Iterator<BlockPos> iterator = this.affectedBlocks.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            if (!BlockProtectionManager.isPlayerPlaced(pos)) {
                iterator.remove();
            }
        }
    }
}
