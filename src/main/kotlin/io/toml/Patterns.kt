package io.toml

internal object Patterns {
    // A valid env-var name: non-empty, starts with letter or '_'
    private const val VAR_NAME = """[A-Za-z_][A-Za-z0-9_]*"""
    // Optional default value — everything up to the closing '}', including empty string
    private const val DEFAULT_VAL = """(?::[^}]*)?"""
    // One complete env-var expression, e.g. ${DB_PORT:8080}
    internal const val SINGLE = """\$\{$VAR_NAME$DEFAULT_VAL\}"""

    /** Matches exactly one standalone env-var expression. */
    internal val SINGLE_REGEX = Regex("""^$SINGLE$""")

    /**
     * Matches a complete TOML value that is either:
     *  - a single env-var: `${VAR}` / `${VAR:default}` / `${VAR:}`
     *  - a bracket list of env-vars: `[ ${V1}, ${V2:x}, ${V3:} ]`
     */
    internal val VALUE_REGEX =
        Regex("""^(?:$SINGLE|[\[]\s*$SINGLE(?:\s*,\s*$SINGLE)*\s*[]])$""")

    /**
     * Strip an inline TOML comment (`# …`) from [value], but only outside
     * `${…}` so that `#` characters inside default values are preserved.
     */
    internal fun stripInlineComment(value: String): String {
        var depth = 0
        for (i in value.indices) {
            when (value[i]) {
                '{' -> depth++
                '}' -> if (depth > 0) depth--
                '#' -> if (depth == 0) return value.substring(0, i)
            }
        }
        return value
    }

    /** Returns true when [rawValuePart] (text after `=`, comments allowed) is a valid env-var value. */
    internal fun isEnvVarValue(rawValuePart: String): Boolean =
        VALUE_REGEX.matches(stripInlineComment(rawValuePart).trim())
}
