package com.theomachy;

import com.mojang.serialization.Codec;
import com.theomachy.entity.Ally;
import com.theomachy.entity.Beast;
import com.theomachy.entity.Idol;
import com.theomachy.entity.Titan;
import com.theomachy.entity.Worshipper;
import com.theomachy.world.CloudBlock;
import com.theomachy.world.Realm;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/** Everything the mod adds to the game. */
public final class Reg {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Theomachy.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Theomachy.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Theomachy.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Theomachy.ID);
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, Theomachy.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Theomachy.ID);

    // --- sounds
    public static final RegistryObject<SoundEvent> ASCEND = sound("ascend"), THUNDER = sound("thunder"), BOOM = sound("boom"), WAVE = sound("wave"), QUAKE = sound("quake"), GATE = sound("gate"), CHAINS = sound("chains"), CHOIR = sound("choir"),
            LYRE = sound("lyre"), HORN = sound("horn"), HEART = sound("heart"), ROAR = sound("roar"), STEP = sound("step"), CROW = sound("crow"), COINS = sound("coins"), WHISPER = sound("whisper");

    // --- creatures
    private static final Map<Beast.Kind, RegistryObject<EntityType<Beast>>> BEASTS = new EnumMap<>(Beast.Kind.class);
    private static final Map<Ally.Kind, RegistryObject<EntityType<Ally>>> ALLIES = new EnumMap<>(Ally.Kind.class);
    private static final Map<Beast.Kind, RegistryObject<Item>> EGGS = new EnumMap<>(Beast.Kind.class);

    static {
        int[][] shell = { { 0x5A3A26, 0xE8D8B8 }, { 0xB89A78, 0x6A4A32 }, { 0x3E5A3A, 0x9BE05A }, { 0x6A8A5A, 0xD8C8A8 }, { 0x1E1A1E, 0x46F0C8 }, { 0x8A6A4A, 0xE8DCC8 }, { 0xC89A4A, 0x7A4A1E }, { 0x3A3246, 0xD8B45A }, { 0x6A6A66, 0xE8E8E0 }, { 0x3A1E12, 0xFFB04A } };
        for (Beast.Kind k : Beast.Kind.values()) {
            BEASTS.put(k, ENTITIES.register(k.id(), () -> {
                EntityType.Builder<Beast> b = EntityType.Builder.<Beast>of((t, l) -> k.titan() ? new Titan((EntityType<? extends Titan>) (EntityType<?>) t, l, k) : k == Beast.Kind.HARPY ? new com.theomachy.entity.Harpy(t, l) : new Beast(t, l, k), MobCategory.MONSTER).sized(k.wide, k.high)
                        .clientTrackingRange(k.titan() ? 16 : 10).updateInterval(2);
                return (k.titan() || k == Beast.Kind.CERBERUS ? b.fireImmune() : b).build(k.id());
            }));
            int[] c = shell[k.ordinal()];
            EGGS.put(k, ITEMS.register(k.id() + "_spawn_egg", () -> new ForgeSpawnEggItem(BEASTS.get(k), c[0], c[1], new Item.Properties())));
        }
        for (Ally.Kind k : Ally.Kind.values()) {
            ALLIES.put(k, ENTITIES.register(k.id(), () -> EntityType.Builder.<Ally>of((t, l) -> new Ally(t, l, k), MobCategory.MISC).sized(k.wide, k.high).fireImmune().clientTrackingRange(8).updateInterval(2).build(k.id())));
        }
    }

    public static final RegistryObject<EntityType<Worshipper>> WORSHIPPER = ENTITIES.register("worshipper", () -> EntityType.Builder.<Worshipper>of(Worshipper::new, MobCategory.CREATURE).sized(0.6f, 1.85f).clientTrackingRange(8).build("worshipper"));
    public static final RegistryObject<EntityType<Idol>> IDOL = ENTITIES.register("idol", () -> EntityType.Builder.<Idol>of(Idol::new, MobCategory.MISC).sized(1.6f, 5).fireImmune().clientTrackingRange(10).updateInterval(200).build("idol"));

    // --- blocks and items
    public static final RegistryObject<Block> CLOUD = BLOCKS.register("cloud", () -> new CloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2f).sound(SoundType.WOOL).noCollission().noOcclusion().lightLevel(s -> 4)));
    private static final RegistryObject<Item> CLOUD_ITEM = ITEMS.register("cloud", () -> new BlockItem(CLOUD.get(), new Item.Properties()));
    private static final RegistryObject<Item> WORSHIPPER_EGG = ITEMS.register("worshipper_spawn_egg", () -> new ForgeSpawnEggItem(WORSHIPPER, 0xF0E8D8, 0x3A7A9A, new Item.Properties()));
    /** The drink of the gods: it fills them with ichor again. */
    public static final RegistryObject<Item> NECTAR = ITEMS.register("nectar", () -> new NectarItem(new Item.Properties().stacksTo(16)));

    private static final RegistryObject<Codec<? extends ChunkGenerator>> REALM = GENERATORS.register("realm", () -> Realm.CODEC);
    private static final RegistryObject<CreativeModeTab> TAB = TABS.register("theomachy", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.theomachy")).icon(() -> new ItemStack(NECTAR.get())).displayItems((params, out) -> {
        out.accept(NECTAR.get());
        out.accept(WORSHIPPER_EGG.get());
        EGGS.values().forEach(e -> out.accept(e.get()));
        out.accept(CLOUD_ITEM.get());
    }).build());

    private static RegistryObject<SoundEvent> sound(String name) {
        // heard from a long way off when it's played loud
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Theomachy.ID, name)));
    }

    public static EntityType<Beast> beast(Beast.Kind k) {
        return BEASTS.get(k).get();
    }

    public static EntityType<Ally> ally(Ally.Kind k) {
        return ALLIES.get(k).get();
    }

    static void init(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        SOUNDS.register(bus);
        GENERATORS.register(bus);
        TABS.register(bus);
        bus.addListener(Reg::attributes);
    }

    private static void attributes(EntityAttributeCreationEvent e) {
        BEASTS.forEach((k, t) -> e.put(t.get(), k.attributes().build()));
        ALLIES.forEach((k, t) -> e.put(t.get(), k.attributes().build()));
        e.put(WORSHIPPER.get(), Worshipper.attributes().build());
    }

    private Reg() {
    }
}
