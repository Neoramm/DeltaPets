plugins {
  id("com.gradleup.shadow")
}

val profileName = providers.gradleProperty("deltapets.profile").orElse("all").get()

dependencies {
  rootProject.subprojects
    .filter { it.childProjects.isEmpty() && it != project && it.name != "platform-velocity" }
    .forEach { module ->
      implementation(module)
    }
}

tasks {
  jar {
    enabled = false
  }
  shadowJar {
    val suffix = if (profileName == "all") "" else "-$profileName"
    archiveBaseName.set("DeltaPets$suffix")
    archiveClassifier.set("")
    mergeServiceFiles()
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
  }
  assemble {
    dependsOn(shadowJar)
  }
}
