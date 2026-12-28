package dev.nova;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import java.util.Collections;

public class NovaClient implements ClientModInitializer {
    public static final Freecam FREECAM = new Freecam();
    public static final BlockEsp ESP = new BlockEsp();
    public static final Modules.Tracers TRACERS = new Modules.Tracers();
    public static final Modules.MobEsp MOBS = new Modules.MobEsp();

    @Override
    public void onInitializeClient() {
        ModuleManager.loadServers();
        Modules.ArmorAlert armor = new Modules.ArmorAlert();
        Collections.addAll(ModuleManager.MODULES,
            new Modules.KillAura(), new Modules.AimBot(), new Modules.TriggerBot(),
            new Modules.AirJump(), new Modules.Jesus(), new Modules.Step(), new Modules.AutoTotem(), new Modules.AutoDodge(),
            new Modules.Speed(), new Modules.Flight(), new Modules.Spider(),
            ESP, MOBS, TRACERS, new Modules.Glide(), new Modules.AutoWalk(),
            new Modules.AutoTool(), new Modules.Zoom(), FREECAM, new Modules.Fullbright(), new Modules.HighJump(),
            new Modules.AutoSprint(), new Modules.NoFall(), armor, new Modules.AutoEat());
        ClientTickEvents.END_CLIENT_TICK.register(ModuleManager::tick);
        HudRenderCallback.EVENT.register((ctx, counter) -> { armor.render(ctx); Hud.render(ctx); });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ESP::render);
    }
}
