pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://repo.papermc.io/repository/maven-public/")
    }
}

rootProject.name = "DeltaPets"

val coreModules = listOf(
    ":deltapets-api",
    ":deltapets-core",
    ":deltapets-storage:storage-spi",
    ":deltapets-storage:storage-sql",
    ":deltapets-render:render-packets",
    ":deltapets-platforms:platform-paper",
    ":deltapets-platforms:dist-bundle",
)

val optionalModules = mapOf(
    "storage-mongo" to ":deltapets-storage:storage-mongo",
    "render-physical" to ":deltapets-render:render-physical",
    "render-bedrock" to ":deltapets-render:render-bedrock",
    "feature-cosmetics-actions" to ":deltapets-features:feature-cosmetics-actions",
    "feature-care-missions" to ":deltapets-features:feature-care-missions",
    "feature-backpack-pickup" to ":deltapets-features:feature-backpack-pickup",
    "feature-rpg-progression" to ":deltapets-features:feature-rpg-progression",
    "feature-rpg-combat" to ":deltapets-features:feature-rpg-combat",
    "feature-duels" to ":deltapets-features:feature-duels",
    "feature-economy-shop" to ":deltapets-features:feature-economy-shop",
    "feature-gacha-breeding" to ":deltapets-features:feature-gacha-breeding",
    "feature-simulator-prison" to ":deltapets-features:feature-simulator-prison",
    "feature-skyblock-suite" to ":deltapets-features:feature-skyblock-suite",
    "feature-editors" to ":deltapets-features:feature-editors",
    "hook-modelengine" to ":deltapets-hooks:hook-modelengine",
    "hook-bettermodel" to ":deltapets-hooks:hook-bettermodel",
    "hook-customassets" to ":deltapets-hooks:hook-customassets",
    "hook-mythicmobs" to ":deltapets-hooks:hook-mythicmobs",
    "hook-protection" to ":deltapets-hooks:hook-protection",
    "hook-economy" to ":deltapets-hooks:hook-economy",
    "hook-skills-npcs" to ":deltapets-hooks:hook-skills-npcs",
    "platform-velocity" to ":deltapets-platforms:platform-velocity",
)

val profile = providers.gradleProperty("deltapets.profile").orElse("all").get()
val explicitModules = providers.gradleProperty("deltapets.modules").orNull

val moduleDependencies = mapOf(
    "feature-duels" to listOf("feature-rpg-combat"),
    "feature-rpg-combat" to listOf("feature-rpg-progression"),
)

fun resolveClosure(initial: Set<String>): Set<String> {
    val resolved = linkedSetOf<String>()
    val queue = ArrayDeque(initial)
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        if (!resolved.add(current)) continue
        for (dep in moduleDependencies[current].orEmpty()) {
            queue.addLast(dep)
        }
    }
    return resolved
}

val rawSelectedKeys: Set<String> = when {
    !explicitModules.isNullOrBlank() -> explicitModules.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    profile == "cosmetic-hub" -> setOf(
        "feature-cosmetics-actions",
        "feature-economy-shop",
        "feature-editors",
        "hook-economy",
    )
    profile == "survival-rpg" -> setOf(
        "render-physical",
        "feature-cosmetics-actions",
        "feature-care-missions",
        "feature-backpack-pickup",
        "feature-rpg-progression",
        "feature-rpg-combat",
        "feature-duels",
        "feature-editors",
        "hook-modelengine",
        "hook-bettermodel",
        "hook-mythicmobs",
        "hook-protection",
        "hook-economy",
        "hook-skills-npcs",
    )
    profile == "skyblock-mmorpg" -> setOf(
        "feature-cosmetics-actions",
        "feature-rpg-progression",
        "feature-rpg-combat",
        "feature-economy-shop",
        "feature-gacha-breeding",
        "feature-skyblock-suite",
        "feature-editors",
        "hook-modelengine",
        "hook-bettermodel",
        "hook-customassets",
        "hook-protection",
        "hook-economy",
        "hook-skills-npcs",
    )
    profile == "prison-simulator" -> setOf(
        "feature-economy-shop",
        "feature-gacha-breeding",
        "feature-simulator-prison",
        "feature-editors",
        "hook-economy",
        "hook-skills-npcs",
    )
    else -> optionalModules.keys
}

val selectedKeys = resolveClosure(rawSelectedKeys)

include(*coreModules.toTypedArray())
for (key in selectedKeys) {
    val path = optionalModules[key]
        ?: error("Unknown deltapets module '$key'. Valid options: ${optionalModules.keys.sorted()}")
    include(path)
}
