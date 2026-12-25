plugins { kotlin("jvm") }
kotlin { jvmToolchain(17) }
dependencies {
    implementation("com.badlogicgames.gdx:gdx:1.14.2")
    testImplementation("junit:junit:4.13.2")
}
tasks.register<JavaExec>("writeQaSnapshots") {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.jchua.thornveil.QaSnapshots")
    args(rootProject.file("artifacts/fixtures").absolutePath)
}
