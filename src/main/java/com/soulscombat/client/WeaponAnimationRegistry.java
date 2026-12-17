package com.soulscombat.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.soulscombat.client.animation.WeaponAnimationSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Which stance animations each weapon tag uses. Resource packs can override; F3+T reloads. */
final class WeaponAnimationRegistry extends SimpleJsonResourceReloadListener {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    static final WeaponAnimationRegistry INSTANCE = new WeaponAnimationRegistry();

    private Map<TagKey<Item>, WeaponAnimationSet> byTag = Map.of();

    private WeaponAnimationRegistry() {
        super(GSON, "weapon_animations");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<TagKey<Item>, WeaponAnimationSet> loaded = new LinkedHashMap<>();
        files.forEach((id, json) -> {
            try {
                var set = GSON.fromJson(json, WeaponAnimationSet.class);
                loaded.put(TagKey.create(Registries.ITEM, ResourceLocation.parse(set.itemTag())), set);
            } catch (RuntimeException e) {
                LOG.error("Invalid weapon animation set {}: {}", id, e.getMessage());
            }
        });
        byTag = loaded;
        LOG.info("Loaded {} weapon animation sets", loaded.size());
    }

    static Optional<WeaponAnimationSet> forStack(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        return INSTANCE.byTag.entrySet().stream()
                .filter(e -> stack.is(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst();
    }
}
