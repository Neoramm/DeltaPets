plugins {
  id("com.gradleup.shadow")
  id("xyz.jpenilla.run-paper")
}

dependencies {
  api(project(":deltapets-api"))
  implementation(project(":deltapets-core"))
  implementation(project(":deltapets-storage:storage-sql"))
  implementation(project(":deltapets-render:render-packets"))

  compileOnly(libs.paper.api)
  implementation(libs.fastminimessage)
  implementation(libs.trigger.engine.paper)

  testImplementation(libs.paper.api)
  testImplementation(libs.trigger.engine.core)
}

tasks {
  processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("paper-plugin.yml") {
      expand("version" to pluginVersion)
    }
  }
  shadowJar {
    archiveBaseName.set("DeltaPets-Paper")
    archiveClassifier.set("")
    mergeServiceFiles()
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
  }
  assemble {
    dependsOn(shadowJar)
  }
  runServer {
    minecraftVersion("26.2")
  }
  test {
    jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off")
  }
}
