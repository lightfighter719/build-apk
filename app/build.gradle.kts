import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.android.application)
}

abstract class GenerateLauncherIconTask : DefaultTask() {
    @get:Input
    abstract val iconUrl: Property<String>

    @get:OutputDirectory
    abstract val outputResDir: DirectoryProperty

    @TaskAction
    fun generate() {
        System.setProperty("java.awt.headless", "true")

        val outDir = outputResDir.get().asFile
        outDir.deleteRecursively()
        outDir.mkdirs()

        val url = iconUrl.get().trim()
        if (url.isEmpty()) return

        val client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build()

        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("User-Agent", "Mozilla/5.0 (compatible; AndroidApkBuilder/1.0)")
            .GET()
            .build()

        val response = client.send(request, HttpResponse.BodyHandlers.ofByteArray())
        require(response.statusCode() in 200..299) {
            "Failed to download APP_ICON_URL '$url' (HTTP ${response.statusCode()})."
        }

        val sourceImage = ImageIO.read(ByteArrayInputStream(response.body()))
            ?: error("Failed to decode image from APP_ICON_URL '$url'. Please provide a valid PNG or JPG image URL.")

        val cropSize = minOf(sourceImage.width, sourceImage.height)
        val cropX = (sourceImage.width - cropSize) / 2
        val cropY = (sourceImage.height - cropSize) / 2
        val cropped = sourceImage.getSubimage(cropX, cropY, cropSize, cropSize)

        // Adaptive icon foreground (108dp @ xxxhdpi = 432x432, full-bleed center-cropped)
        val foregroundDir = File(outDir, "drawable-xxxhdpi").apply { mkdirs() }
        ImageIO.write(
            resizeSquare(cropped, 432),
            "png",
            File(foregroundDir, "ic_launcher_custom_foreground.png")
        )

        val anydpiDir = File(outDir, "mipmap-anydpi").apply { mkdirs() }
        val adaptiveXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
                <background android:drawable="@color/app_banner_color" />
                <foreground android:drawable="@drawable/ic_launcher_custom_foreground" />
            </adaptive-icon>
        """.trimIndent() + "\n"
        File(anydpiDir, "ic_launcher_custom.xml").writeText(adaptiveXml)
        File(anydpiDir, "ic_launcher_custom_round.xml").writeText(adaptiveXml)

        // Legacy / fallback mipmap densities
        val densities = mapOf(
            "mipmap-mdpi" to 48,
            "mipmap-hdpi" to 72,
            "mipmap-xhdpi" to 96,
            "mipmap-xxhdpi" to 144,
            "mipmap-xxxhdpi" to 192
        )
        for ((folder, size) in densities) {
            val dir = File(outDir, folder).apply { mkdirs() }
            val squareIcon = resizeSquare(cropped, size)
            ImageIO.write(squareIcon, "png", File(dir, "ic_launcher_custom.png"))
            ImageIO.write(clipToCircle(squareIcon), "png", File(dir, "ic_launcher_custom_round.png"))
        }
    }

    private fun resizeSquare(source: BufferedImage, targetSize: Int): BufferedImage {
        var current = source
        while (current.width / 2 >= targetSize && current.height / 2 >= targetSize) {
            val nextW = (current.width / 2).coerceAtLeast(targetSize)
            val nextH = (current.height / 2).coerceAtLeast(targetSize)
            current = drawScaled(current, nextW, nextH)
        }
        return if (current.width == targetSize && current.height == targetSize && current.type == BufferedImage.TYPE_INT_ARGB) {
            current
        } else {
            drawScaled(current, targetSize, targetSize)
        }
    }

    private fun drawScaled(source: BufferedImage, width: Int, height: Int): BufferedImage {
        val output = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = output.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.drawImage(source, 0, 0, width, height, null)
        } finally {
            g.dispose()
        }
        return output
    }

    private fun clipToCircle(source: BufferedImage): BufferedImage {
        val size = source.width
        val output = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = output.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
            g.fill(Ellipse2D.Double(0.0, 0.0, size.toDouble(), size.toDouble()))
            g.composite = AlphaComposite.SrcIn
            g.drawImage(source, 0, 0, null)
        } finally {
            g.dispose()
        }
        return output
    }
}

val configuredAppIconUrl = (project.findProperty("APP_ICON_URL") as? String)?.trim().orEmpty()
if (configuredAppIconUrl.isNotEmpty()) {
    require(configuredAppIconUrl.startsWith("http://") || configuredAppIconUrl.startsWith("https://")) {
        "Invalid APP_ICON_URL '$configuredAppIconUrl'. Expected an http:// or https:// image URL."
    }
}

android {
    namespace = "com.jessejesse.jessejesse"
    compileSdk = 35 // Simplified for stability

    defaultConfig {
        applicationId = "com.jessejesse.jessejesse"
        minSdk = 27
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Inject variables from gradle.properties
        val appName = project.findProperty("APP_NAME") as? String ?: "Jesse App"
        val appUrl = project.findProperty("APP_URL") as? String ?: "https://google.com"
        val rawBannerColor = (project.findProperty("APP_BANNER_COLOR") as? String)?.trim().orEmpty()
        val appBannerColor = if (rawBannerColor.isEmpty()) {
            "#6200EE"
        } else {
            val withHash = if (rawBannerColor.startsWith("#")) rawBannerColor else "#$rawBannerColor"
            val expanded = if (Regex("^#[0-9A-Fa-f]{3}$").matches(withHash)) {
                "#${withHash[1]}${withHash[1]}${withHash[2]}${withHash[2]}${withHash[3]}${withHash[3]}"
            } else {
                withHash
            }
            require(Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$").matches(expanded)) {
                "Invalid APP_BANNER_COLOR '$rawBannerColor'. Expected a hex color like #6200EE or #FF6200EE."
            }
            expanded
        }

        manifestPlaceholders["appName"] = appName
        manifestPlaceholders["appIcon"] = if (configuredAppIconUrl.isNotEmpty()) "@mipmap/ic_launcher_custom" else "@mipmap/ic_launcher"
        manifestPlaceholders["appRoundIcon"] = if (configuredAppIconUrl.isNotEmpty()) "@mipmap/ic_launcher_custom_round" else "@mipmap/ic_launcher_round"
        resValue("string", "app_name", appName)
        resValue("color", "app_banner_color", appBannerColor)
        buildConfigField("String", "APP_URL", "\"$appUrl\"")
        buildConfigField("String", "APP_BANNER_COLOR", "\"$appBannerColor\"")
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

androidComponents {
    onVariants { variant ->
        if (configuredAppIconUrl.isNotEmpty()) {
            val capName = variant.name.replaceFirstChar { it.uppercase() }
            val iconTask = tasks.register<GenerateLauncherIconTask>("generate${capName}LauncherIcon") {
                iconUrl.set(configuredAppIconUrl)
            }
            variant.sources.res?.addGeneratedSourceDirectory(
                iconTask,
                GenerateLauncherIconTask::outputResDir
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}