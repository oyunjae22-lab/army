package kr.armory.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class GunItem extends Item {

    public final GunType type;

    public GunItem(GunType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof GunItem;
    }

    public static GunState state(ItemStack stack) {
        return stack.getOrDefault(ArmoryComponents.GUN_STATE, GunState.EMPTY);
    }

    public static void setState(ItemStack stack, GunState s) {
        stack.set(ArmoryComponents.GUN_STATE, s);
    }

    /** 총으로 블록을 우클릭해도 아무 일도 일어나지 않는다. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return InteractionResult.FAIL;
    }

    /** 우클릭은 조준 토글이며, 실제 처리는 클라이언트 패킷을 받아 서버에서 한다. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.CONSUME;
    }

    /** 총으로는 블록을 캘 수 없다. */
    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity entity) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(type.displayName);
    }
}
