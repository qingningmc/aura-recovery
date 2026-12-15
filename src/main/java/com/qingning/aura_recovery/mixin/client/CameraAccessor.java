package com.qingning.aura_recovery.mixin.client;

import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface CameraAccessor {

    @Accessor("pos")
    Vec3d aura_recovery$getPos();

    @Accessor("pos")
    void aura_recovery$setPos(Vec3d pos);

    @Accessor("thirdPerson")
    void aura_recovery$setThirdPerson(boolean thirdPerson);

    @Invoker("setRotation")
    void aura_recovery$invokeSetRotation(float yaw, float pitch);
}
