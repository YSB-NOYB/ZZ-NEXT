// ZZ-NEXT — zz 转接层在 Minecraft 26.3 / NeoForge 上的移植版。
//
// 定位（总监 2026-12-25）：作为 ZZCORE-NEXT（zz-core 的 26.3 移植）的前置依赖。
// 本 mod 只带四接缝契约镜像（照 HBMZZ-ZZ 薄桥原样搬），不引任何内核 jar、
// 不带任何内核数值——zz-core 以外部 jar 接线，内核跑在外部接线程序里，
// 经 ZZKernelBridge 契约接进来；玩家在游戏内注册的方块电脑/平板终端玩。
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
    // ZZCORE-NEXT：zz-core 冻结线 4ee7e67 的 26.3 移植，外部 jar 接线（同 JVM
    // 直接 API，总监 2026-12-25）。compileOnly——运行时由外部接线程序放入类路径，
    // 本 mod 不打包它（纯 Java 库，非 mod 依赖，声明 mod 依赖会被 Forge 拒载）。
    compileOnly(files("../ZZCORE-NEXT/build/libs/zzcore-next-0.1.0+mc26.3.jar"))
    // 测试：四接缝镜像的纯 Java 单测（不碰 Minecraft 类，headless 跑）。
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    // 接线测试需要 zzcore-next 真 jar（StubKernel 之外验证契约对接）
    testImplementation(files("../ZZCORE-NEXT/build/libs/zzcore-next-0.1.0+mc26.3.jar"))
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}