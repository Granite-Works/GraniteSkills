package dev.granite.graniteskills.common.source;

import dev.granite.graniteskills.api.item.ItemFilter;
import dev.granite.graniteskills.api.item.ItemFilterMeta;
import dev.granite.graniteskills.api.item.LootItemFilter;
import dev.granite.graniteskills.api.item.PotionData;
import dev.granite.graniteskills.api.registry.NamespacedId;
import dev.granite.graniteskills.api.skill.Skill;
import dev.granite.graniteskills.api.source.*;
import dev.granite.graniteskills.api.source.type.BlockXpSource;
import dev.granite.graniteskills.common.GraniteSkillsPlugin;
import dev.granite.graniteskills.common.api.implementation.ApiConfigNode;
import dev.granite.graniteskills.common.config.ConfigurateLoader;
import dev.granite.graniteskills.common.source.parser.BlockSourceParser;
import dev.granite.graniteskills.common.source.parser.ParsingExtension;
import dev.granite.graniteskills.common.source.parser.util.*;
import dev.granite.graniteskills.common.util.file.ConfigUpdate;
import dev.granite.graniteskills.common.util.file.FileUtil;
import dev.granite.graniteskills.common.util.text.TextUtil;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class SourceLoader {

    private final GraniteSkillsPlugin plugin;
    private final ConfigurateLoader configurateLoader;
    private final SourceFileUpdates fileUpdates = new SourceFileUpdates();

    public SourceLoader(GraniteSkillsPlugin plugin) {
        this.plugin = plugin;
        // Register utility serializers
        BaseContext context = new BaseContext(plugin.getApi());
        TypeSerializerCollection sourceSerializers = TypeSerializerCollection.builder()
                .register(ItemFilterMeta.class, new UtilitySerializer<>(new ItemFilterMetaParser(), context))
                .register(ItemFilter.class, new UtilitySerializer<>(new ItemFilterParser(), context))
                .register(LootItemFilter.class, new UtilitySerializer<>(new LootItemFilterParser(), context))
                .register(PotionData.class, new UtilitySerializer<>(new PotionDataParser(), context))
                .register(BlockXpSource.BlockXpSourceState.class, new UtilitySerializer<>(new BlockSourceParser.BlockSourceStateParser(), context))
                .build();
        this.configurateLoader = new ConfigurateLoader(plugin, sourceSerializers);
    }

    public List<XpSource> loadSources(Skill skill, File contentDirectory, boolean loadEmbedded) {
        File sourceFile = new File(contentDirectory, "sources/" + skill.name().toLowerCase(Locale.ROOT) + ".yml");
        String fileName = "sources/" + skill.name().toLowerCase(Locale.ROOT) + ".yml";
        SourceLoadDiagnostics diagnostics = new SourceLoadDiagnostics(skill.getId().toString(), sourceFile.getPath());
        diagnostics.setDiskFileExists(sourceFile.isFile());
        try {
            Map<String, ConfigurationNode> embeddedSources = new ConcurrentHashMap<>();
            ConfigurationNode fileDefault = null;
            // Attempt to load embedded file
            ConfigurationNode embedded = configurateLoader.loadEmbeddedFileOrNull(fileName);
            if (loadEmbedded && embedded == null) {
                diagnostics.setEmbeddedFallbackUsed(true);
            }
            if (loadEmbedded && embedded != null) {
                // Get the node containing default values in the file
                fileDefault = embedded.node("default");

                // Load each embedded source
                addToMap(embedded, embeddedSources);
            }

            // Load each user source file
            ConfigurationNode user = configurateLoader.loadUserFile(sourceFile);

            ConfigurationNode userDefault = user.node("default");

            Map<String, ConfigurationNode> userSources = new HashMap<>();
            addToMap(user, userSources);

            if (updateUserFile(embeddedSources, userSources, sourceFile, embedded, user, skill)) {
                // Reload file if updated
                user = configurateLoader.loadUserFile(sourceFile);
                userDefault = user.node("default");
                userSources = new HashMap<>();
                addToMap(user, userSources);
            }

            // Merge embedded and user sources
            Map<String, ConfigurationNode> sources = new HashMap<>();
            Set<String> sourceNames = new LinkedHashSet<>();
            sourceNames.addAll(userSources.keySet());
            if (loadEmbedded) {
                sourceNames.addAll(embeddedSources.keySet());
            }

            for (String sourceName : sourceNames) {
                ConfigurationNode userNode = userSources.get(sourceName);
                ConfigurationNode embeddedNode = loadEmbedded ? embeddedSources.get(sourceName) : null;
                if (userNode == null && embeddedNode == null) {
                    continue;
                }
                if (userNode == null) {
                    diagnostics.recover(sourceName);
                }
                ConfigurationNode merged;
                if (loadEmbedded && fileDefault != null) {
                    merged = configurateLoader.mergeNodes(fileDefault, embeddedNode, userDefault, userNode);
                } else if (userNode != null) {
                    merged = configurateLoader.mergeNodes(userDefault, userNode);
                } else {
                    merged = embeddedNode;
                }
                sources.put(sourceName, merged);
            }

            // Deserialize each source
            List<XpSource> deserializedSources = new ArrayList<>();
            for (Map.Entry<String, ConfigurationNode> entry : sources.entrySet()) {
                String sourceName = entry.getKey();
                if (SourceLegacyAnvilIds.isSupersededLegacy(sourceName, sources.keySet())) {
                    diagnostics.reject(sourceName, "superseded by " + SourceLegacyAnvilIds.LEGACY_TO_CANONICAL.get(sourceName));
                    continue;
                }
                ConfigurationNode sourceNode = entry.getValue();

                NamespacedId id = NamespacedId.of(NamespacedId.GRANITESKILLS, sourceName);

                String type = sourceNode.node("type").getString();
                if (type == null) {
                    diagnostics.reject(sourceName, "missing type");
                    continue;
                }
                try {
                    applyNodeReplacements(sourceNode, sourceNode, sourceName);
                    XpSource source = parseSourceFromType(type, sourceNode, sourceName);
                    if (source != null && source.getXp() > 0.0) {
                        deserializedSources.add(source);
                        registerMenuItem(source, sourceNode);
                    } else {
                        diagnostics.reject(sourceName, "not version-valid or non-positive xp");
                    }
                } catch (RuntimeException e) {
                    diagnostics.reject(sourceName, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                }
            }
            diagnostics.setEmbeddedFileExists(embedded != null);
            diagnostics.setEmbeddedSourceKeys(embeddedSources.keySet());
            diagnostics.setDiskSourceKeys(userSources.keySet());
            diagnostics.setMergedSourceKeys(sources.keySet());
            diagnostics.setVersionValidSources(deserializedSources.size());
            plugin.getSkillManager().registerSourceDiagnostics(skill, diagnostics);
            return deserializedSources;
        } catch (Exception e) {
            plugin.logger().warn("Error loading source file " + fileName + ": " + e.getMessage());
            e.printStackTrace();
            diagnostics.setFatalError(e.getMessage());
            plugin.getSkillManager().registerSourceDiagnostics(skill, diagnostics);
            return new ArrayList<>();
        }
    }

    public boolean updateUserFile(Map<String, ConfigurationNode> embeddedSources, Map<String, ConfigurationNode> userSources,
            File userFile, @Nullable ConfigurationNode embedded, ConfigurationNode user, Skill skill) throws IOException {
        String skillName = userFile.getName();

        if (embedded == null) {
            return false;
        }

        boolean updatedFileVersion = false;

        int embeddedVersion = embedded.node("file_version").getInt(0);
        int userVersion = user.node("file_version").getInt(0);

        if (userVersion < embeddedVersion) {
            Map<Integer, ConfigUpdate> updates = fileUpdates.getFileUpdates().getOrDefault(skill, new ConcurrentHashMap<>());
            // Apply all the numbered updates from versions user + 1 to embedded
            for (int updateTo = userVersion + 1; updateTo <= embeddedVersion; updateTo++) {
                ConfigUpdate configUpdate = updates.get(updateTo);
                if (configUpdate != null) {
                    configUpdate.apply(embedded, user);
                }
            }

            user.node("file_version").set(embeddedVersion);
            updatedFileVersion = true;
        }

        // We won't update the file if the file_version in the user file is not behind
        if (!updatedFileVersion) {
            return false;
        }

        int addedSources = 0;
        // Don't update these skills with new sources because users on the legacy preset will have sources duplicated between multiple skills
        if (!skillName.contains("alchemy") && !skillName.contains("agility") && !skillName.contains("enchanting")) {
            for (Entry<String, ConfigurationNode> embeddedEntry : embeddedSources.entrySet()) {
                String sourceName = embeddedEntry.getKey();
                // Skip if already in user source
                if (userSources.containsKey(sourceName)) {
                    continue;
                }
                ConfigurationNode embeddedSource = embeddedEntry.getValue();
                // Set embedded source to user file
                user.node("sources").node(sourceName).set(embeddedSource);
                addedSources++;
            }
        }

        int addedTags = 0;
        // Copy missing tags
        for (Object tagKey : embedded.node("tags").childrenMap().keySet()) {
            if (user.node("tags", tagKey).empty()) {
                user.node("tags", tagKey).set(embedded.node("tags", tagKey));
                addedTags++;
            }
        }

        FileUtil.saveYamlFile(userFile, user);
        String path = plugin.getPluginFolder().toPath().relativize(userFile.toPath()).toString();
        plugin.logger().info("Updated " + path + " with " + addedSources + " new source(s) and " + addedTags + " new tag(s). " +
                "If you had removed default sources they will be added back. Set the xp of the source to 0 to disable them instead.");
        return true;
    }

    public Map<SourceTag, List<XpSource>> loadTags(Skill skill, File contentDirectory) {
        File sourceFile = new File(contentDirectory, "sources/" + skill.name().toLowerCase(Locale.ROOT) + ".yml");
        try {
            Map<SourceTag, List<XpSource>> tagMap = new ConcurrentHashMap<>();

            ConfigurationNode user = configurateLoader.loadUserFile(sourceFile);

            for (SourceTag tag : SourceTag.ofSkill(skill)) {
                ConfigurationNode tagNode = user.node("tags").node(tag.name().toLowerCase(Locale.ROOT));

                // Parse sources from string list
                List<XpSource> sourceList = new ArrayList<>();
                for (String sourceString : tagNode.getList(String.class, new ArrayList<>())) {
                    if (sourceString.equals("*")) { // Add all sources in skill
                        sourceList.addAll(skill.getSources());
                    } else if (sourceString.startsWith("*") || sourceString.endsWith("*")) { // Add all wildcard sources in skill
                        sourceList.addAll(getFilteredSource(skill.getSources(), sourceString));
                    } else if (sourceString.startsWith("!")) { // Remove source if starts with !
                        if (sourceString.startsWith("!*") || sourceString.endsWith("*")) { // Add all wildcard sources in skill
                            sourceList.removeAll(getFilteredSource(sourceList, sourceString));
                        } else {
                            NamespacedId id = NamespacedId.fromDefault(sourceString.substring(1));
                            XpSource source = plugin.getSkillManager().getSourceById(id);
                            if (source != null) {
                                sourceList.remove(source);
                            }
                        }
                    } else { // Add raw source name
                        XpSource source = plugin.getSkillManager().getSourceById(NamespacedId.fromDefault(sourceString));
                        if (source != null) {
                            sourceList.add(source);
                        }
                    }
                }

                tagMap.put(tag, sourceList);
            }

            return tagMap;
        } catch (Exception e) {
            plugin.logger().warn("Error loading tags in sources file " + sourceFile.getName() + ": " + e.getMessage());
            e.printStackTrace();
            // Return map with empty lists for each tag
            Map<SourceTag, List<XpSource>> fallback = new ConcurrentHashMap<>();
            for (SourceTag tag : SourceTag.ofSkill(skill)) {
                fallback.put(tag, new ArrayList<>());
            }
            return fallback;
        }
    }

    private Collection<XpSource> getFilteredSource(List<XpSource> sources, String rawFilter) {
        String filter = rawFilter.replace("!", "").replace("*", "").toLowerCase(Locale.ROOT);
        boolean isEndingWildcard = rawFilter.endsWith("*");
        boolean isBeginningWildcard = rawFilter.startsWith("*") || rawFilter.startsWith("!");

        if (isBeginningWildcard && !isEndingWildcard) {
            return sources.stream().filter(source -> source.name().toLowerCase().endsWith(filter)).collect(Collectors.toList());
        } else if (isEndingWildcard && !isBeginningWildcard) {
            return sources.stream().filter(source -> source.name().toLowerCase().startsWith(filter)).collect(Collectors.toList());
        } else {
            return sources.stream().filter(source -> source.name().toLowerCase().contains(filter)).collect(Collectors.toList());
        }
    }

    private void addToMap(ConfigurationNode root, Map<String, ConfigurationNode> sourcesMap) {
        root.node("sources").childrenMap().forEach((key, sourceNode) -> {
            String sourceName = key.toString();
            if (!sourceNode.isMap()) { // Replace leaf node to a child node with key _value
                try {
                    sourceNode.node("_value").set(sourceNode.raw());
                } catch (SerializationException e) {
                    throw new RuntimeException(e);
                }
            }
            sourcesMap.put(sourceName, sourceNode);
        });
    }

    @Nullable
    private XpSource parseSourceFromType(String type, ConfigurationNode sourceNode, String sourceName) {
        NamespacedId sourceTypeId = NamespacedId.fromDefault(type.toLowerCase(Locale.ROOT));
        SourceType sourceType = plugin.getSourceTypeRegistry().get(sourceTypeId);

        XpSourceParser<?> parser = sourceType.getParser();

        SourceContext context = new SourceContext(plugin.getApi(), sourceType, sourceName);
        try {
            XpSource source = (XpSource) parser.parse(ApiConfigNode.toApi(sourceNode), context);
            // Apply parsing extensions, if any
            for (ParsingExtension extension : plugin.getSourceTypeRegistry().getParsingExtensions(sourceType)) {
                source = extension.parse(source);
            }
            if (source.isVersionValid()) {
                return source;
            } else {
                return null;
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            throw new IllegalArgumentException("Error deserializing source of type " + type + ": " + e.getMessage());
        }
    }

    private void registerMenuItem(XpSource source, ConfigurationNode sourceNode) {
        // Parse menu item if present
        ConfigurationNode menuNode = sourceNode.node("menu_item");
        if (!menuNode.virtual()) {
            plugin.getItemRegistry().getSourceMenuItems().parseAndRegisterMenuItem(source, menuNode);
        }
        // Parse unit name if present
        ConfigurationNode unitNode = sourceNode.node("unit");
        if (!unitNode.virtual()) {
            plugin.getItemRegistry().getSourceMenuItems().registerSourceUnit(source, unitNode.getString());
        }
    }

    /**
     * Searches baseNode for any String values with placeholders marked between curly braces
     * and replaces them with the corresponding value from parentNode where the key of the parentNode is the placeholder value
     *
     * @param baseNode The baseNode to search for placeholders and modify
     * @param parentNode The parentNode to get the replacement values from
     */
    private void applyNodeReplacements(ConfigurationNode baseNode, ConfigurationNode parentNode, String sourceName) throws SerializationException {
        for (ConfigurationNode child : baseNode.childrenMap().values()) {
            String text = child.getString();
            if (text != null) {
                // Get all placeholders between curly braces in text
                List<String> placeholders = TextUtil.getPlaceholders(text);
                for (String placeholder : placeholders) {
                    if (placeholder.equals("key")) { // Replace key with source name
                        child.set(text.replace("{key}", sourceName));
                        continue;
                    }
                    if (placeholder.equals("value")) {
                        child.set(text.replace("{value}", String.valueOf(parentNode.node("_value").raw())));
                    }
                    // Get replacement value from parentNode
                    String[] path = placeholder.split("\\."); // Split placeholder into path by periods
                    String replacement = parentNode.node((Object[]) path).getString();
                    if (replacement != null) {
                        // Replace placeholder with replacement value
                        child.set(text.replace("{" + placeholder + "}", replacement));
                    }
                }
            } else {
                applyNodeReplacements(child, parentNode, sourceName); // Recursively search for placeholders
            }
        }
    }

    public static final class SourceLoadDiagnostics {
        private final String skillId;
        private final String diskPath;
        private boolean diskFileExists;
        private boolean embeddedFileExists;
        private final Set<String> diskSourceKeys = new LinkedHashSet<>();
        private final Set<String> embeddedSourceKeys = new LinkedHashSet<>();
        private final Set<String> mergedSourceKeys = new LinkedHashSet<>();
        private int versionValidSources;
        private final Map<String, String> rejectedSources = new LinkedHashMap<>();
        private final Set<String> recoveredFromEmbedded = new LinkedHashSet<>();
        private String fatalError = "";
        private boolean embeddedFallbackUsed;

        public SourceLoadDiagnostics(String skillId, String diskPath) {
            this.skillId = skillId;
            this.diskPath = diskPath;
        }

        public String skillId() {
            return skillId;
        }

        public String diskPath() {
            return diskPath;
        }

        public boolean diskFileExists() {
            return diskFileExists;
        }

        public boolean embeddedFileExists() {
            return embeddedFileExists;
        }

        public int diskSourceKeyCount() {
            return diskSourceKeys.size();
        }

        public int embeddedSourceKeyCount() {
            return embeddedSourceKeys.size();
        }

        public int mergedSourceKeyCount() {
            return mergedSourceKeys.size();
        }

        public int versionValidSources() {
            return versionValidSources;
        }

        public Map<String, String> rejectedSources() {
            return Collections.unmodifiableMap(rejectedSources);
        }

        public Set<String> recoveredFromEmbedded() {
            return Collections.unmodifiableSet(recoveredFromEmbedded);
        }

        void recover(String sourceName) {
            recoveredFromEmbedded.add(sourceName);
        }

        void reject(String sourceName, String reason) {
            rejectedSources.put(sourceName, reason);
        }

        public String fatalError() {
            return fatalError;
        }

        public boolean embeddedFallbackUsed() {
            return embeddedFallbackUsed;
        }

        void setEmbeddedFallbackUsed(boolean embeddedFallbackUsed) {
            this.embeddedFallbackUsed = embeddedFallbackUsed;
        }

        void setDiskFileExists(boolean exists) {
            this.diskFileExists = exists;
        }

        void setEmbeddedFileExists(boolean exists) {
            this.embeddedFileExists = exists;
        }

        void setDiskSourceKeys(Collection<String> keys) {
            this.diskSourceKeys.clear();
            this.diskSourceKeys.addAll(keys);
        }

        void setEmbeddedSourceKeys(Collection<String> keys) {
            this.embeddedSourceKeys.clear();
            this.embeddedSourceKeys.addAll(keys);
        }

        void setMergedSourceKeys(Collection<String> keys) {
            this.mergedSourceKeys.clear();
            this.mergedSourceKeys.addAll(keys);
        }

        void setVersionValidSources(int count) {
            this.versionValidSources = count;
        }

        void setFatalError(String error) {
            this.fatalError = error == null ? "" : error;
        }
    }

}
