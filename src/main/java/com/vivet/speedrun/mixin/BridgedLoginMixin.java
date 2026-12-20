package com.vivet.speedrun.mixin;

import com.vivet.speedrun.GameVersion;
import com.vivet.speedrun.client.BridgedConnection;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class BridgedLoginMixin {
    @Shadow
    @Final
    private Connection connection;

    @ModifyArg(method = "handleKey", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/crypto/SessionKeyExchange;createClientSide(Ljava/lang/String;IJZ)Lnet/minecraft/util/crypto/SessionKeyExchange;"),
            index = 1)
    private int vivet$signedProtocol(int protocol) {
        return ((BridgedConnection) this.connection).vivet$saidBuilt() ? GameVersion.BUILT_PROTOCOL : protocol;
    }
}
