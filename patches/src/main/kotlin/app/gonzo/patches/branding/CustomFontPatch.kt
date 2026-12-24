package app.gonzo.patches.branding

import app.gonzo.patches.shared.Constants.COMPATIBILITY_TIZENTUBE
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringOption
import org.w3c.dom.Element
import java.io.File

private const val REGULAR_NAME = "MyFont-Regular.ttf"
private const val BOLD_NAME = "MyFont-Bold.ttf"

@Suppress("unused")
val customFontPatch = resourcePatch(
    name = "Custom Font",
    description = "Uses your own Regular (400) and Bold (700) TTF files.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_TIZENTUBE)

    val regularFontFile by stringOption(
        key = "regularFontFile",
        default = "/storage/emulated/0/Download/Roboto-Regular.ttf",
        title = "Regular font file",
        description = "Absolute path to the regular TTF on the patching device.",
        required = true,
    )

    val boldFontFile by stringOption(
        key = "boldFontFile",
        default = "/storage/emulated/0/Download/Roboto-Bold.ttf",
        title = "Bold font file",
        description = "Absolute path to the bold TTF on the patching device.",
        required = true,
    )

    execute {
        fun copyFont(path: String?, name: String) {
            val source = File(path?.trim().orEmpty())
            if (!source.isFile || !source.canRead()) {
                throw PatchException("Font file not readable: $path")
            }
            get("assets/fonts/$name", copy = false).apply {
                parentFile.mkdirs()
                writeBytes(source.readBytes())
            }
        }

        copyFont(regularFontFile, REGULAR_NAME)
        copyFont(boldFontFile, BOLD_NAME)

        document("assets/fonts/fonts.xml").use { document ->
            val nodes = document.getElementsByTagName("family")
            val families = (0 until nodes.length).map { nodes.item(it) as Element }

            val sans = families.firstOrNull { it.getAttribute("name") == "sans-serif" }
                ?: throw PatchException("sans-serif family not found in fonts.xml")
            // The unnamed pages="0" family is the default when Roboto is unavailable.
            val fallback = families.firstOrNull {
                !it.hasAttribute("name") && it.getAttribute("pages") == "0"
            } ?: throw PatchException("Default family not found in fonts.xml")

            for (family in listOf(sans, fallback)) {
                while (family.hasChildNodes()) family.removeChild(family.firstChild)

                for ((weight, file) in listOf("400" to REGULAR_NAME, "700" to BOLD_NAME)) {
                    val font = document.createElement("font")
                    font.setAttribute("weight", weight)
                    font.setAttribute("style", "normal")
                    font.textContent = file
                    family.appendChild(font)
                }
            }
        }
    }
}
