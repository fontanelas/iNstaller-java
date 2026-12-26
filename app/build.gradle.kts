plugins {
    application
}

group = "org.example"
// the only place where the version of the application is written
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation("tools.jackson.core:jackson-databind:3.3.1")
    // JavaFX ships the Windows binaries under the "win" classifier
    listOf("base", "graphics", "controls", "fxml", "media").forEach {
        implementation("org.openjfx:javafx-$it:21.0.5:win")
    }
    implementation("com.github.luben:zstd-jni:1.6.0-3")
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.libtorrent4j:libtorrent4j:2.1.0-39")
    runtimeOnly("org.libtorrent4j:libtorrent4j-windows:2.1.0-39")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// gives the program its own version at run time
tasks.processResources {
    val appVersion = project.version.toString()
    inputs.property("version", appVersion)
    filesMatching("version.properties") {
        expand("version" to appVersion)
    }
}

application {
    mainClass = "ui.Main"
}

// The DLL ships inside the jar; Windows can only load it from a file on disk
val extractNatives = tasks.register<Sync>("extractNatives") {
    from(configurations.runtimeClasspath.map { classpath ->
        classpath.filter { it.name.startsWith("libtorrent4j-windows") }.map { zipTree(it) }
    })
    include("lib/x86_64/*.dll")
    eachFile { path = name }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("natives"))
}

val libtorrentDll = layout.buildDirectory.file("natives/libtorrent4j.dll").get().asFile.absolutePath

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    dependsOn(extractNatives)
    systemProperty("libtorrent4j.jni.path", libtorrentDll)
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

tasks.withType<JavaExec>().configureEach {
    dependsOn(extractNatives)
    systemProperty("libtorrent4j.jni.path", libtorrentDll)
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
