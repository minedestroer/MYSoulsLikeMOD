package com.soulscombat.server;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.soulscombat.core.Moveset;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Data-driven weapon definitions; /reload picks up edits. */
public final class WeaponMovesetManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final WeaponMovesetManager INSTANCE = new WeaponMovesetManager();

    private Map<TagKey<Item>, Moveset> byTag = Map.of();

    private WeaponMovesetManager() {
        super(GSON, "movesets");
    }

    public static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<TagKey<Item>, Moveset> loaded = new LinkedHashMap<>();
        files.forEach((id, json) -> {
            try {
                Moveset moveset = GSON.fromJson(json, Moveset.class);
                var tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(moveset.itemTag()));
                loaded.put(tag, moveset);
            } catch (RuntimeException e) {
                LOG.error("Invalid moveset {}: {}", id, e.getMessage());
            }
        });
        byTag = loaded;
        LOG.info("Loaded {} weapon movesets", loaded.size());
    }

    public static Optional<Moveset> forStack(ItemStack stack) {
        if (stack.isEmpty()) return Optional.empty();
        return INSTANCE.byTag.entrySet().stream()
                .filter(e -> stack.is(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst();
    }
}
