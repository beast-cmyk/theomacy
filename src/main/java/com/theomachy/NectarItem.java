package com.theomachy;

import com.theomachy.god.Divine;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class NectarItem extends Item {
    NectarItem(Properties p) {
        super(p);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
        if (e instanceof ServerPlayer p) {
            Divine d = Divine.of(p);
            d.ichor = Divine.FULL;
            java.util.Arrays.fill(d.wait, 0);
            p.heal(p.getMaxHealth());
            if (d.god() == null) {
                // it's too strong for anyone else
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3));
                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
            }
        }
        if (!(e instanceof Player p) || !p.getAbilities().instabuild) {
            s.shrink(1);
        }
        return s;
    }

    @Override
    public int getUseDuration(ItemStack s) {
        return 28;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand h) {
        return ItemUtils.startUsingInstantly(level, p, h);
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }
}
