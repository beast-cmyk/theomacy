package com.theomachy.client;

import com.theomachy.Reg;
import com.theomachy.Theomachy;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Beast;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Everything the player's own game has to be told about when it starts. */
@Mod.EventBusSubscriber(modid = Theomachy.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Client {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (Beast.Kind k : Beast.Kind.values()) {
            e.registerEntityRenderer(Reg.beast(k), Monsters.of(k));
        }
        for (Ally.Kind k : Ally.Kind.values()) {
            e.registerEntityRenderer(Reg.ally(k), Monsters.of(k));
        }
        e.registerEntityRenderer(Reg.WORSHIPPER.get(), People::new);
        e.registerEntityRenderer(Reg.IDOL.get(), Statues::new);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer r) {
                r.addLayer(new Costume(r, Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer()));
            }
        }
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        Keys.register(e);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("gods", new Hud());
    }

    @SubscribeEvent
    public static void skies(RegisterDimensionSpecialEffectsEvent e) {
        e.register(new ResourceLocation(Theomachy.ID, "olympus"), new Skies.Olympus());
        e.register(new ResourceLocation(Theomachy.ID, "underworld"), new Skies.Underworld());
    }

    @SubscribeEvent
    public static void files(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) m -> {
            Shape.forget();
            PlayerClips.forget();
            Monsters.forget();
        });
    }

    /** What happens while playing, as against while starting. */
    @Mod.EventBusSubscriber(modid = Theomachy.ID, value = Dist.CLIENT)
    public static final class Play {
        @SubscribeEvent
        public static void arm(RenderArmEvent e) {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e.getPlayer()) instanceof PlayerRenderer r) {
                Costume.firstPerson(e.getPlayer(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight(), e.getArm() == HumanoidArm.RIGHT, r.getModel());
            }
        }

        private Play() {
        }
    }

    private Client() {
    }
}
