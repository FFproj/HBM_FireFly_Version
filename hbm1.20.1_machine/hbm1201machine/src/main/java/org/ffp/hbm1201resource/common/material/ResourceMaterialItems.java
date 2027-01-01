package org.ffp.hbm1201resource.common.material;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.fireflytech.core.api.material.MaterialItemProvider;
import com.fireflytech.core.api.material.MaterialShape;
import com.fireflytech.core.api.material.MaterialStack;
import org.ffp.hbm1201resource.common.item.MaterialItem;
import org.ffp.hbm1201resource.common.item.MaterialItemLookup;
import org.ffp.hbm1201resource.common.item.ScrapItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@link MaterialItemProvider} backed by the resource module's generated material items and
 * foundry scraps.
 */
public final class ResourceMaterialItems implements MaterialItemProvider {

    public static final ResourceMaterialItems INSTANCE = new ResourceMaterialItems();

    private record TagRef(ResourceLocation material, MaterialShape shape) {}

    private static volatile Map<TagKey<Item>, TagRef> tagIndex;

    private ResourceMaterialItems() {}

    /**
     * Common-tag index ({@code forge:ingots/iron}, ...). Vanilla and other mods' items reach the
     * crucible through these tags, exactly like the old ore-dictionary lookups.
     */
    private static Map<TagKey<Item>, TagRef> index() {
        Map<TagKey<Item>, TagRef> map = tagIndex;
        if (map != null) return map;
        map = new HashMap<>();
        for (MaterialInfo info : MaterialData.ALL) {
            // Every tag-capable shape, not just the autogen list: vanilla iron/gold ingots and
            // redstone dust have common tags even though the material autogen has no such item.
            for (MaterialShape shape : MaterialShape.values()) {
                TagKey<Item> tag = MaterialItemLookup.tagFor(info.id(), shape);
                if (tag != null) {
                    map.putIfAbsent(tag, new TagRef(MoltenRegistration.rl(info.id()), shape));
                }
            }
        }
        tagIndex = map;
        return map;
    }

    @Override
    public ItemStack itemFor(ResourceLocation material, MaterialShape shape, int count) {
        return MaterialItemLookup.itemFor(material, shape, count);
    }

    @Override
    public List<MaterialStack> materialsOf(ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        if (stack.getItem() instanceof MaterialItem materialItem) {
            return List.of(new MaterialStack(
                MoltenRegistration.rl(materialItem.material().id()),
                materialItem.shape().q(stack.getCount())));
        }
        if (stack.getItem() instanceof ScrapItem) {
            MaterialStack contents = ScrapItem.contents(stack);
            return contents == null ? List.of() : List.of(contents);
        }
        // Tag fallback for vanilla/other mods' items (old ore-dictionary path).
        Map<TagKey<Item>, TagRef> index = index();
        var tags = stack.getTags().iterator();
        while (tags.hasNext()) {
            TagRef ref = index.get(tags.next());
            if (ref != null) {
                return List.of(new MaterialStack(ref.material(), ref.shape().q(stack.getCount())));
            }
        }
        return List.of();
    }

    @Override
    public String displayName(ResourceLocation material) {
        return MaterialItemLookup.nameOf(material);
    }
}
