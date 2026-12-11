package io.github.woxakv.koreaderlauncher.presentation.architecture

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Screens build their controls from the design-system module's Ko components, never from Material's
 * own. This scans the Kotlin sources of the presentation and app modules (the design-system module
 * is the only one allowed to import them) and fails on a raw control import.
 */
class DesignLanguageArchitectureTest {

    private val rawControls = setOf(
        "Button", "TextButton", "OutlinedButton", "FilledTonalButton", "IconButton",
        "Switch", "RadioButton", "Checkbox", "AlertDialog",
        "DropdownMenu", "DropdownMenuItem", "TabRow", "Tab", "OutlinedTextField", "TextField",
        "HorizontalDivider", "Divider",
    )

    // Gradle runs unit tests with the module directory as the working directory.
    private val moduleDir = File(System.getProperty("user.dir"))

    private val scannedRoots = listOf(
        File(moduleDir, "src/main"),
        File(moduleDir.parentFile, "app/src/main"),
    )

    @Test
    fun `screens import no raw Material control`() {
        val sources = scannedRoots.flatMap { root -> root.walkTopDown().filter { it.extension == "kt" }.toList() }
        check(sources.size > 50) { "Expected to scan the presentation and app sources, found ${sources.size} files" }

        val violations = sources.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (isRawControlImport(line)) {
                    "${file.relativeTo(moduleDir.parentFile)}:${index + 1}: ${line.trim()}"
                } else {
                    null
                }
            }
        }

        assertEquals(
            "Use the Ko components from the design-system module instead:\n" + violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun `screens hard-code no corner radius or outline width`() {
        val sources = scannedRoots.flatMap { root -> root.walkTopDown().filter { it.extension == "kt" }.toList() }
        val violations = sources.flatMap { file ->
            file.readLines().mapIndexedNotNull { index, line ->
                if (isLiteralShapeToken(line)) "${file.relativeTo(moduleDir.parentFile)}:${index + 1}: ${line.trim()}" else null
            }
        }

        assertEquals(
            "Corner radius and border width are the user's Design tokens; read them from LocalKoShape " +
                "or use a Ko component:\n" + violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun `the check recognises a literal corner radius or outline width`() {
        assertTrue(isLiteralShapeToken("    .clip(RoundedCornerShape(8.dp))"))
        assertTrue(isLiteralShapeToken("    .border(KoShape.OutlineWidth, color, shape)"))
        assertTrue(isLiteralShapeToken("    val r = KoShape.CornerRadius"))
        assertFalse(isLiteralShapeToken("    RoundedCornerShape(LocalKoShape.current.cornerRadius)"))
        assertFalse(isLiteralShapeToken("    .border(1.dp, color, CircleShape)"))
    }

    @Test
    fun `the check recognises raw control imports`() {
        assertTrue(isRawControlImport("import androidx.compose.material3.Button"))
        assertTrue(isRawControlImport("import androidx.compose.material3.Switch"))
        assertTrue(isRawControlImport("import androidx.compose.material3.*"))
        assertFalse(isRawControlImport("import androidx.compose.material3.Text"))
        assertFalse(isRawControlImport("import androidx.compose.material3.ButtonDefaults"))
    }

    private fun isRawControlImport(line: String): Boolean {
        val trimmed = line.trim()
        val prefix = "import androidx.compose.material3."
        if (!trimmed.startsWith(prefix)) return false
        val name = trimmed.removePrefix(prefix)
        return name == "*" || name in rawControls
    }

    private fun isLiteralShapeToken(line: String): Boolean =
        Regex("""RoundedCornerShape\(\s*\d""").containsMatchIn(line) ||
            "KoShape.CornerRadius" in line || "KoShape.OutlineWidth" in line
}
