package com.taboia872.androidassist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.BoldHighlight
import dev.snipme.highlights.model.ColorHighlight
import dev.snipme.highlights.model.SyntaxLanguage
import dev.snipme.highlights.model.SyntaxThemes

/**
 * SYNTAX HIGHLIGHTING of the code blocks.
 *
 * The highlighter is `dev.snipme:highlights` (the one the markdown
 * renderer itself uses), so the colours of a code block are the SAME
 * palette of every markdown renderer that uses it — no custom colouring.
 *
 * THE LANGUAGE: the fence declares it (```kotlin, ```python). The
 * highlighter knows a fixed set (kotlin, java, javascript, typescript,
 * python, rust, go, swift, c, cpp, csharp, dart, ruby, php, perl, shell,
 * coffeescript) and matches the name IGNORING THE CASE. The common
 * aliases of the fences (js, ts, sh, bash, py, kt) are mapped here,
 * because a model writes ```js and not ```javascript.
 *
 * A language the highlighter does not know falls back to the DEFAULT
 * one: the code is still shown, only without the keyword colours.
 */
object CodeHighlighter {

    /** The fence name -> the language of the highlighter. */
    private val ALIASES: Map<String, SyntaxLanguage> = mapOf(
        "kt" to SyntaxLanguage.KOTLIN,
        "kotlin" to SyntaxLanguage.KOTLIN,
        "java" to SyntaxLanguage.JAVA,
        "js" to SyntaxLanguage.JAVASCRIPT,
        "jsx" to SyntaxLanguage.JAVASCRIPT,
        "javascript" to SyntaxLanguage.JAVASCRIPT,
        "ts" to SyntaxLanguage.TYPESCRIPT,
        "tsx" to SyntaxLanguage.TYPESCRIPT,
        "typescript" to SyntaxLanguage.TYPESCRIPT,
        "py" to SyntaxLanguage.PYTHON,
        "python" to SyntaxLanguage.PYTHON,
        "rs" to SyntaxLanguage.RUST,
        "rust" to SyntaxLanguage.RUST,
        "go" to SyntaxLanguage.GO,
        "golang" to SyntaxLanguage.GO,
        "swift" to SyntaxLanguage.SWIFT,
        "c" to SyntaxLanguage.C,
        "cpp" to SyntaxLanguage.CPP,
        "c++" to SyntaxLanguage.CPP,
        "cs" to SyntaxLanguage.CSHARP,
        "csharp" to SyntaxLanguage.CSHARP,
        "c#" to SyntaxLanguage.CSHARP,
        "dart" to SyntaxLanguage.DART,
        "rb" to SyntaxLanguage.RUBY,
        "ruby" to SyntaxLanguage.RUBY,
        "php" to SyntaxLanguage.PHP,
        "perl" to SyntaxLanguage.PERL,
        "sh" to SyntaxLanguage.SHELL,
        "bash" to SyntaxLanguage.SHELL,
        "zsh" to SyntaxLanguage.SHELL,
        "shell" to SyntaxLanguage.SHELL,
        "coffee" to SyntaxLanguage.COFFEESCRIPT,
        "coffeescript" to SyntaxLanguage.COFFEESCRIPT
    )

    /** The language of a fence, or DEFAULT when it is not known. */
    fun languageOf(fenceLanguage: String?): SyntaxLanguage {
        val name = fenceLanguage?.trim()?.lowercase()?.removeSuffix("fence")?.trim()
        if (name.isNullOrEmpty()) return SyntaxLanguage.DEFAULT
        return ALIASES[name] ?: SyntaxLanguage.DEFAULT
    }

    /** True when the fence declares a language the highlighter knows. */
    fun knowsLanguage(fenceLanguage: String?): Boolean {
        val name = fenceLanguage?.trim()?.lowercase()?.removeSuffix("fence")?.trim()
        if (name.isNullOrEmpty()) return false
        return ALIASES.containsKey(name)
    }

    /**
     * The code with the colours of the theme.
     *
     * The theme follows the APP's theme (the app has its own light/dark
     * choice, not the system's), so the code block always has contrast
     * with the bubble behind it.
     */
    @Composable
    fun highlight(
        code: String,
        fenceLanguage: String?,
        darkMode: Boolean
    ): AnnotatedString {
        // The builder is remembered: a new one re-analyses the code on
        // every recomposition.
        val theme = remember(darkMode) {
            SyntaxThemes.default(darkMode = darkMode)
        }
        val builder = remember(darkMode) {
            Highlights.Builder().theme(theme)
        }
        val language = languageOf(fenceLanguage)
        // The analysis runs off the composition (the code can be long).
        val highlighted = remember(code, language, darkMode) {
            try {
                builder.code(code).language(language).build().getHighlights()
            } catch (e: Exception) {
                emptyList()
            }
        }
        return remember(highlighted, code, theme) {
            buildAnnotatedString {
                // The BASE colour of the whole block (the theme's `code`).
                withStyle(SpanStyle(color = argb(theme.code))) {
                    append(code)
                }
                highlighted.forEach { h ->
                    val style = when (h) {
                        is ColorHighlight -> SpanStyle(color = argb(h.rgb))
                        is BoldHighlight -> SpanStyle(fontWeight = FontWeight.Bold)
                    }
                    addStyle(
                        style = style,
                        start = h.location.start,
                        end = h.location.end
                    )
                }
            }
        }
    }

    /**
     * The highlighter gives the colours as RGB (6 digits, NO alpha byte:
     * `0xededed`). Compose's `Color(Int)` reads an INT as **ARGB**, so
     * `Color(0xededed)` is `0x00ededed` — ALPHA ZERO, and the text
     * disappears. The alpha byte is forced to 0xFF here.
     */
    private fun argb(rgb: Int): Color = Color(rgb or (0xFF shl 24))
}
