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

// ---- packaging: a portable zip and a setup wizard, both with their own reduced Java ----

// only what the program and its libraries use goes into the Java that ships with it
val javaModules = listOf(
    "java.base", "java.desktop", "java.logging", "java.net.http", "java.prefs", "java.scripting",
    "java.sql", "java.xml", "jdk.crypto.ec", "jdk.httpserver", "jdk.jfr", "jdk.unsupported",
)
val appName = "iNstaller"
val appVersion = version.toString()
val jpackage = File(System.getProperty("java.home"), "bin/jpackage.exe").absolutePath
val packageDir = layout.buildDirectory.dir("package").get().asFile
val distDir = layout.buildDirectory.dir("dist")

// the jars, plus the DLL next to them (so its jar is left out)
val packageInput = tasks.register<Sync>("packageInput") {
    from(tasks.jar)
    from(configurations.runtimeClasspath) { exclude("libtorrent4j-windows*") }
    from(extractNatives)
    into(packageDir.resolve("input"))
}

val memoryOptions = listOf(
    "-Xms16m", "-Xmx256m", "-XX:+UseSerialGC", "-XX:MinHeapFreeRatio=10", "-XX:MaxHeapFreeRatio=30",
)

val appImage = tasks.register<Exec>("appImage") {
    description = "Builds the program folder, with iNstaller.exe and its Java."
    dependsOn(packageInput)
    val target = packageDir.resolve("image")
    val input = packageDir.resolve("input")
    val jarName = tasks.jar.get().archiveFileName.get()
    doFirst { target.deleteRecursively() }
    commandLine(
        jpackage, "--type", "app-image",
        "--name", appName, "--app-version", appVersion, "--vendor", "fontanelas",
        "--input", input.absolutePath, "--main-jar", jarName, "--main-class", application.mainClass.get(),
        "--dest", target.absolutePath,
        "--icon", rootProject.file("packaging/iNstaller.ico").absolutePath,
        "--add-modules", javaModules.joinToString(","),
        "--jlink-options", "--strip-native-commands --strip-debug --no-man-pages --no-header-files --compress zip-6",
        "--java-options", "-Dlibtorrent4j.jni.path=\$APPDIR\\libtorrent4j.dll",
        "--java-options", "--enable-native-access=ALL-UNNAMED",
    )
    // keep the memory low: a small heap that is handed back to Windows when it is not used
    args(
        memoryOptions.flatMap { listOf("--java-options", it) },
    )
}

tasks.register<Zip>("portable") {
    description = "Zips the program folder: unzip and run, nothing to install."
    dependsOn(appImage)
    from(packageDir.resolve("image"))
    archiveFileName = "$appName-$appVersion-windows-portable.zip"
    destinationDirectory = distDir
}

tasks.register<Exec>("installer") {
    description = "Builds the setup wizard. Needs WiX Toolset 3."
    dependsOn(appImage)
    val target = packageDir.resolve("installer")
    val image = packageDir.resolve("image/$appName")
    val setup = distDir.get().asFile.resolve("$appName-$appVersion-windows-setup.exe")
    doFirst { target.deleteRecursively() }
    commandLine(
        jpackage, "--type", "exe",
        "--name", appName, "--app-version", appVersion, "--vendor", "fontanelas",
        "--app-image", image.absolutePath, "--dest", target.absolutePath,
        "--license-file", rootProject.file("LICENSE").absolutePath,
        "--win-per-user-install", "--win-dir-chooser", "--win-menu",
        "--win-shortcut", "--win-shortcut-prompt",
        // the same for every version, so that a new setup replaces the old one
        "--win-upgrade-uuid", "6f1c2b7e-8a34-4d55-9c1e-2b7a4f0d9e31",
    )
    doLast { target.resolve("$appName-$appVersion.exe").copyTo(setup, overwrite = true) }
}
