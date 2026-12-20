package dev.granite.graniteskills.common.source;

import dev.granite.graniteskills.api.registry.NamespacedId;
import dev.granite.graniteskills.api.source.SourceIncome;
import dev.granite.graniteskills.api.source.SourceType;
import dev.granite.graniteskills.api.source.SourceValues;
import dev.granite.graniteskills.api.source.XpSource;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.message.MessageKey;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class Source implements XpSource {

    protected final GraniteSkillsPlugin plugin;
    private final SourceValues values;

    public Source(GraniteSkillsPlugin plugin, SourceValues values) {
        this.plugin = plugin;
        this.values = values;
    }

    @Override
    public NamespacedId getId() {
        return values.getId();
    }

    @Override
    public SourceType getType() {
        return values.getType();
    }

    @Override
    public String getDisplayName(Locale locale) {
        SourceType sourceType = getType();
        if (sourceType == null) {
            return getId().getKey();
        }
        String messagePath = "sources." + sourceType.toString().toLowerCase(Locale.ROOT) + "." + getId().getKey().toLowerCase(Locale.ROOT);
        String msg = plugin.getMsg(MessageKey.of(messagePath), locale);
        if (msg.equals(messagePath) && SourceLegacyAnvilIds.LEGACY_TO_CANONICAL.containsKey(getId().getKey())) {
            String canonicalKey = SourceLegacyAnvilIds.LEGACY_TO_CANONICAL.get(getId().getKey());
            String aliasPath = "sources." + sourceType.toString().toLowerCase(Locale.ROOT) + "." + canonicalKey;
            String alias = plugin.getMsg(MessageKey.of(aliasPath), locale);
            if (!alias.equals(aliasPath)) {
                return alias;
            }
        }
        if (msg.equals(messagePath)) {
            // Try to use defined display name
            if (values.getDisplayName() != null) {
                return values.getDisplayName();
            }
            if (sourceType == SourceTypes.BLOCK) {
                return "!!REMOVE!!";
            }
            if (sourceType == SourceTypes.ENTITY) {
                return "<lang:entity.minecraft." + this.getId().getKey() + ">";
            }
        }
        return msg; // Return if exists in messages
    }

    @Override
    public @Nullable String getUnitName(Locale locale) {
        return plugin.getApi().getSourceManager().getUnitName(this, locale);
    }

    @Override
    public String name() {
        return getId().getKey().toUpperCase(Locale.ROOT);
    }

    @Override
    public double getXp() {
        return values.getXp();
    }

    public SourceIncome getIncome() {
        return values.getIncome();
    }

    @Override
    public SourceValues getValues() {
        return values;
    }

    @Override
    public String toString() {
        return getId().toString();
    }

}
