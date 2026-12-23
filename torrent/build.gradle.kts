plugins {
    id("java-library")
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // "api": quem usa este módulo também vê os tipos do core (Pack, PackDownloader)
    api(project(":core"))

    implementation("org.libtorrent4j:libtorrent4j:2.1.0-39")
    runtimeOnly("org.libtorrent4j:libtorrent4j-windows:2.1.0-39")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// A DLL vem dentro do jar; o Windows só a carrega se estiver num ficheiro no disco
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
