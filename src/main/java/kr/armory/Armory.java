package kr.armory;

import kr.armory.item.ArmoryComponents;
import kr.armory.item.GunItem;
import kr.armory.item.GunType;
import kr.armory.net.ArmoryNet;
import kr.armory.server.GunServerLogic;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;

/**
 * Armory — K2C1 / AK-12 을 Paper 플러그인에서 Fabric 모드로 옮긴 공통 진입점.
 * Minecraft 26.1.2 (Mojang 이름, Yarn 없음) 기준.
 */
public final class Armory implements ModInitializer {

    public static final String MOD_ID = "armory";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static Item K2C1;
    public static Item AK12;

    private static Item registerGun(String name, GunType type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item item = new GunItem(type, new Item.Properties().stacksTo(1).setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    @Override
    public void onInitialize() {
        ArmoryComponents.init();
        ArmorySounds.register();
        K2C1 = registerGun("k2c1", GunType.K2C1);
        AK12 = registerGun("ak12", GunType.AK12);

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("guns"),
            net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab.builder()
                .title(net.minecraft.network.chat.Component.literal("Armory"))
                .icon(() -> new net.minecraft.world.item.ItemStack(K2C1))
                .displayItems((context,output) -> {
                    for (Item item : new Item[]{K2C1, AK12}) {
                        var stack = new net.minecraft.world.item.ItemStack(item);
                        GunItem.setState(stack,new kr.armory.item.GunState(30,kr.armory.item.FireMode.SEMI,false));
                        output.accept(stack);
                    }
                }).build());
        ArmoryNet.registerPayloads();
        GunServerLogic.register();

        // 총을 들고 있으면 블록을 놓거나 캘 수 없다.
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                GunItem.isGun(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);

        AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) ->
                GunItem.isGun(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
    }
}
