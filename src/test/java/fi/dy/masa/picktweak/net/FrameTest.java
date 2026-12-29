package fi.dy.masa.picktweak.net;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.UUID;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.component.ResolvableProfile;

// Run in a separate JVM. Bind only the two fixtures when the vanilla pack is absent.
public class FrameTest {
    static void require(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
    static void check(ItemStack source) {
        var original = source.copy();
        source.set(DataComponents.CUSTOM_NAME, Component.literal("Frame"));
        var inv = new Inventory(null, null);
        ItemStack old = new ItemStack(source.getItem());
        require(!ItemStack.isSameItemSameComponents(original, old), "old code lost variant");
        var first = ServerPickService.frameStack(source, true, false, true);
        inv.addAndPickItem(first);
        require(ItemStack.isSameItemSameComponents(original, inv.getItem(inv.getSelectedSlot())), "first pick");
        var next = ServerPickService.frameStack(source, true, false, true);
        require(inv.findSlotMatchingItem(next) == inv.getSelectedSlot(), "repeat pick");
        require(ItemStack.isSameItemSameComponents(source, ServerPickService.frameStack(source,true,true,true)), "Alt copy");
        require(ItemStack.isSameItemSameComponents(old, ServerPickService.frameStack(source,true,true,false)), "disabled");
        require(source.has(DataComponents.CUSTOM_NAME) && !first.has(DataComponents.CUSTOM_NAME), "clean copy");
    }
    public static void main(String[] args) {
        net.minecraft.SharedConstants.setVersion(net.minecraft.DetectedVersion.BUILT_IN);
        net.minecraft.server.Bootstrap.bootStrap();
        for (Item item : new Item[]{Items.TIPPED_ARROW,Items.PLAYER_HEAD}) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) holder.bindComponents(DataComponentMap.EMPTY);
        }
        for(var p : java.util.List.of(Potions.POISON,Potions.LONG_POISON,Potions.STRONG_POISON,Potions.SWIFTNESS)) {
            var arrow = new ItemStack(Items.TIPPED_ARROW);
            arrow.set(DataComponents.POTION_CONTENTS,new PotionContents(p));
            arrow.set(DataComponents.POTION_DURATION_SCALE,0.25f);
            check(arrow);
        }
        var arrow = new ItemStack(Items.TIPPED_ARROW);
        arrow.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.POISON));
        check(arrow);
        var id = UUID.fromString("093a477f-db85-49a8-ad90-2c346c46881c");
        var props = new PropertyMap(ImmutableMultimap.of("textures", new Property("textures","fixture")));
        var head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE,ResolvableProfile.createResolved(new GameProfile(id,"TestPlayer",props)));
        check(head);
        head = new ItemStack(Items.PLAYER_HEAD);
        head.set(DataComponents.PROFILE,ResolvableProfile.createUnresolved(id));
        check(head);
        System.out.println("PASS: 5 arrow and 2 player profile fixtures; first and repeat pick, Alt and disabled data");
    }
}
