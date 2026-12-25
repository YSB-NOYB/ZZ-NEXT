// ZZ-NEXT — zz 转接层在 Minecraft 26.3 / NeoForge 上的移植版。
//
// 定位（总监 2026-12-25）：作为 ZZCORE-NEXT（zz-core 的 26.3 移植）的前置依赖。
// zz-core 移植版到位前，本 mod 只带四接缝契约镜像（照 HBMZZ-ZZ 薄桥原样搬），
// 不引 rbmk-sim、不带任何内核数值——内核适配器在 ZZCORE-NEXT 接线步落地。
plugins {
    java
    id("net.neoforged.moddev") version "2.0.148"
}

group = "com.hbmzz"
version = "0.1.0+mc26.3"

base {
    archivesName = "zz-next"
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

neoForge {
    version = "26.3.0.119"
    mods {
        register("hbmzz_zz") {
            sourceSet(sourceSets.main.get())
        }
    }
}

repositories {
    // 本地镜像仓库：NTM 68MB jar 直连 warfactory 只有 ~13KB/s，经 yxz.ysbdwz.dpdns.org 代理预拉到此处
    maven(url = uri("file:///C:/Users/Administrator/WorkBuddy/Claw/_port_tools/local-repo"))
    maven("https://maven.creeperhost.net/")
    maven("https://repo.warfactory.co/releases") {
        content { includeGroup("com.hbm") }
    }
    mavenCentral()
}

dependencies {
    compileOnly("com.hbm:ntm-next-neoforge:1.1.0+mc26.3") {
        isTransitive = false
    }
    // 测试：四接缝镜像的纯 Java 单测（不碰 Minecraft 类，headless 跑）。
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}