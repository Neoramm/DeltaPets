dependencies {
  implementation(project(":deltapets-api"))
  implementation(project(":deltapets-core"))
  implementation(project(":deltapets-features:feature-rpg-combat"))
  compileOnly(libs.paper.api)
  compileOnly(libs.trigger.engine.paper)

  testImplementation(libs.paper.api)
  testImplementation(libs.trigger.engine.core)
}
