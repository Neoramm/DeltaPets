plugins {
  id("io.papermc.paperweight.userdev")
}

dependencies {
  api(project(":deltapets-api"))
  api(project(":deltapets-storage:storage-spi"))
  paperweight.paperDevBundle(libs.versions.paper)
  compileOnly(libs.fastminimessage)
  compileOnly(libs.trigger.engine.paper)

  testImplementation(libs.trigger.engine.core)
  testImplementation(libs.fastminimessage)
  testImplementation(libs.trigger.engine.paper)
}