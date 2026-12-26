package io.github.kinetic27.mcping;

import io.github.kinetic27.mcping.client.McPingClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(McPingMod.MODID)
public final class McPingMod {
    public static final String MODID = "mcping";

    public McPingMod(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        FMLCommonSetupEvent.getBus(modBusGroup).addListener(this::commonSetup);

        context.registerConfig(ModConfig.Type.SERVER, McPingConfig.SERVER_SPEC);
        context.registerConfig(ModConfig.Type.CLIENT, McPingConfig.CLIENT_SPEC);
        PingSessions.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            McPingClient.register(context);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PingNetwork::register);
    }
}
