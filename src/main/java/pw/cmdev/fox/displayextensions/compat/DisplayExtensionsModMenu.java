package pw.cmdev.fox.displayextensions.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.network.chat.Component;
import pw.cmdev.fox.displayextensions.DisplayCollisionConfig;

public final class DisplayExtensionsModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            DisplayCollisionConfig config = DisplayCollisionConfig.get();
            ConfigBuilder builder = ConfigBuilder.create()
                    .setParentScreen(parent)
                    .setTitle(Component.literal("Display Extensions"));
            ConfigCategory category = builder.getOrCreateCategory(Component.literal("Collisions"));
            ConfigEntryBuilder entries = builder.entryBuilder();

            category.addEntry(entries.startBooleanToggle(
                            Component.literal("Block display collisions"),
                            config.blockDisplayCollisions
                    )
                    .setDefaultValue(true)
                    .setTooltip(Component.literal("Enable collision shapes for block display entities."))
                    .setSaveConsumer(value -> config.blockDisplayCollisions = value)
                    .build());
            category.addEntry(entries.startBooleanToggle(
                            Component.literal("Item display collisions"),
                            config.itemDisplayCollisions
                    )
                    .setDefaultValue(true)
                    .setTooltip(Component.literal("Enable collision shapes for item display entities."))
                    .setSaveConsumer(value -> config.itemDisplayCollisions = value)
                    .build());
            category.addEntry(entries.startBooleanToggle(
                            Component.literal("Player collisions"),
                            config.playerCollisions
                    )
                    .setDefaultValue(true)
                    .setTooltip(Component.literal("Allow players to collide with display entities."))
                    .setSaveConsumer(value -> config.playerCollisions = value)
                    .build());
            category.addEntry(entries.startBooleanToggle(
                            Component.literal("Other entity collisions"),
                            config.otherEntityCollisions
                    )
                    .setDefaultValue(true)
                    .setTooltip(Component.literal("Allow mobs and other entities to collide with display entities."))
                    .setSaveConsumer(value -> config.otherEntityCollisions = value)
                    .build());

            builder.setSavingRunnable(config::save);
            return builder.build();
        };
    }
}
