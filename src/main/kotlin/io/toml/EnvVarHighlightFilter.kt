package io.toml

import com.intellij.codeInsight.highlighting.HighlightErrorFilter
import com.intellij.psi.PsiErrorElement

/**
 * Suppresses [PsiErrorElement] highlights (e.g. `<literal>, '[' or '{' expected, got '$'`)
 * that the TOML parser emits for `${ENV_VAR}` interpolation syntax.
 *
 * [com.intellij.codeInsight.highlighting.HighlightErrorFilter] is the public, stable API
 * that is called by [com.intellij.codeInsight.daemon.impl.DefaultHighlightVisitor] for
 * every `PsiErrorElement` before it is turned into a red squiggle.  Returning `false`
 * from [shouldHighlightErrorElement] drops the highlight entirely.
 *
 */
class EnvVarHighlightFilter : HighlightErrorFilter() {

    /**
     * Returns `false` (= suppress) when the error element sits on a line whose TOML
     * value is a valid env-var expression, or is an env-var element inside a multi-line
     * array.  Returns `true` (= keep) for everything else.
     */
    override fun shouldHighlightErrorElement(element: PsiErrorElement): Boolean {
        val file = element.containingFile ?: return true
        if (!file.name.endsWith(".toml")) return true

        val fileText = file.text ?: return true
        val offset = element.textOffset
        if (offset < 0 || offset >= fileText.length) return true

        val lineStart = fileText.lastIndexOf('\n', offset - 1) + 1
        val lineEnd   = fileText.indexOf('\n', offset).let { if (it == -1) fileText.length else it }
        val line      = fileText.substring(lineStart, lineEnd)

        // ── Case 1: key = ${VAR} (or key = [ ${V1}, ${V2} ]) ──────────────
        val eqIdx = line.indexOf('=')
        if (eqIdx >= 0) {
            val rawValue = line.substring(eqIdx + 1).trim()
            if (Patterns.isEnvVarValue(rawValue)) return false   // suppress
        }

        // ── Case 2: env-var element inside a multi-line array ──────────────
        val lineContent = Patterns.stripInlineComment(line).trim().trimEnd(',').trim()
        if (Patterns.SINGLE_REGEX.matches(lineContent)) {
            var depth = 0
            var i = lineStart - 1
            while (i >= 0) {
                when (fileText[i]) {
                    ']' -> depth++
                    '[' -> {
                        if (depth == 0) {
                            val bLineStart = fileText.lastIndexOf('\n', i - 1) + 1
                            val bLine = fileText.substring(bLineStart, i)
                            if (bLine.contains('=')) return false  // suppress
                        }
                        depth--
                    }
                }
                i--
            }
        }

        return true  // not an env-var → leave the error visible
    }
}

