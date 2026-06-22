package io.toml

import com.intellij.codeInspection.InspectionSuppressor
import com.intellij.codeInspection.SuppressQuickFix
import com.intellij.psi.PsiElement

/**
 * Suppresses TOML inspection warnings produced by environment-variable interpolation
 * syntax (`${VAR}`, `${VAR:default}`, `${VAR:}`).
 *
 * Rules enforced:
 *  - The variable name **must not be empty** (`${}` is not suppressed).
 *  - The env-var **must be the complete TOML value**, not embedded inside other text
 *    (e.g. `prefix_${HOST}_suffix` is not suppressed).
 *  - Arrays whose every element is an env-var expression are fully suppressed,
 *    both single-line (`[ ${A}, ${B:x} ]`) and multi-line.
 *
 * Registered in `plugin.xml` as a `lang.inspectionSuppressor` for the TOML language.
 */
class EnvVarInspectionSuppressor : InspectionSuppressor {

    override fun isSuppressedFor(element: PsiElement, toolId: String): Boolean =
        checkSingleLineValue(element) || checkMultiLineArrayItem(element)

    // ------------------------------------------------------------------
    // 1. Primary check: the value portion of `key = <value>` on one line
    // ------------------------------------------------------------------

    private fun checkSingleLineValue(element: PsiElement): Boolean {
        val fileText = element.containingFile?.text ?: return false
        val offset = element.textOffset
        if (offset < 0 || offset >= fileText.length) return false

        val lineStart = fileText.lastIndexOf('\n', offset - 1) + 1
        val lineEnd = fileText.indexOf('\n', offset).let { if (it == -1) fileText.length else it }
        val line = fileText.substring(lineStart, lineEnd)

        val eqIdx = line.indexOf('=')
        if (eqIdx < 0) return false

        // Take everything after '=' and strip a trailing inline comment
        val rawValue = line.substring(eqIdx + 1).trim()
        return Patterns.isEnvVarValue(rawValue)
    }

    // ------------------------------------------------------------------
    // 2. Fallback: an env-var that is a single element in a multi-line array
    //    list = [
    //        ${VAL1},
    //        ${VAL2:default}
    //    ]
    // ------------------------------------------------------------------

    private fun checkMultiLineArrayItem(element: PsiElement): Boolean {
        val fileText = element.containingFile?.text ?: return false
        val offset = element.textOffset
        if (offset < 0 || offset >= fileText.length) return false

        val lineStart = fileText.lastIndexOf('\n', offset - 1) + 1
        val lineEnd = fileText.indexOf('\n', offset).let { if (it == -1) fileText.length else it }

        // Strip comment, trailing comma, and whitespace — what remains must be a single env-var
        val lineContent = Patterns.stripInlineComment(fileText.substring(lineStart, lineEnd))
            .trim()
            .trimEnd(',')
            .trim()
        if (!Patterns.SINGLE_REGEX.matches(lineContent)) return false

        // Walk backwards in the raw text to find an unclosed '[' that belongs to a key = [
        var depth = 0
        var i = lineStart - 1
        while (i >= 0) {
            when (fileText[i]) {
                ']' -> depth++
                '[' -> {
                    if (depth == 0) {
                        // The line that contains this '[' must have an '=' (key-value assignment)
                        val bLineStart = fileText.lastIndexOf('\n', i - 1) + 1
                        val bLine = fileText.substring(bLineStart, i)
                        return bLine.contains('=')
                    }
                    depth--
                }
            }
            i--
        }
        return false
    }

    override fun getSuppressActions(element: PsiElement?, toolId: String): Array<SuppressQuickFix> =
        SuppressQuickFix.EMPTY_ARRAY

}