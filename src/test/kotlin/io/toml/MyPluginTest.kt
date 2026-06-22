package io.toml

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Tests for [EnvVarInspectionSuppressor].
 *
 * The core pattern logic lives in [Patterns] and is exercised here without any
 * PSI / IDE infrastructure. The PSI-level [EnvVarInspectionSuppressor.isSuppressedFor]
 * method is tested with TOML files through [BasePlatformTestCase].
 */
class EnvVarInspectionSuppressorTest : BasePlatformTestCase() {

    // ======================================================================
    // SINGLE_REGEX — one standalone env-var expression
    // ======================================================================

    fun `test SINGLE_REGEX - required var no default`() {
        assertTrue(Patterns.SINGLE_REGEX.matches("\${DB_URL}"))
    }

    fun `test SINGLE_REGEX - optional var with numeric default`() {
        assertTrue(Patterns.SINGLE_REGEX.matches("\${DB_PORT:8080}"))
    }

    fun `test SINGLE_REGEX - optional var with empty default`() {
        assertTrue(Patterns.SINGLE_REGEX.matches("\${ENV_VALUE:}"))
    }

    fun `test SINGLE_REGEX - underscore-prefixed name`() {
        assertTrue(Patterns.SINGLE_REGEX.matches("\${_PRIVATE_VAR:fallback}"))
    }

    fun `test SINGLE_REGEX - name with digits`() {
        assertTrue(Patterns.SINGLE_REGEX.matches("\${VAR_123}"))
    }

    fun `test SINGLE_REGEX - default with special chars`() {
        // Default may contain '/', '-', '.', etc.
        assertTrue(Patterns.SINGLE_REGEX.matches("\${BASE_URL:http://localhost}"))
    }

    // ------ must NOT match -------------------------------------------------

    fun `test SINGLE_REGEX rejects empty var name`() {
        assertFalse(Patterns.SINGLE_REGEX.matches("\${}"))
    }

    fun `test SINGLE_REGEX rejects digit-leading var name`() {
        assertFalse(Patterns.SINGLE_REGEX.matches("\${1VAR}"))
    }

    fun `test SINGLE_REGEX rejects unclosed brace`() {
        assertFalse(Patterns.SINGLE_REGEX.matches("\${UNCLOSED"))
    }

    fun `test SINGLE_REGEX rejects lone dollar`() {
        assertFalse(Patterns.SINGLE_REGEX.matches("$"))
    }

    fun `test SINGLE_REGEX rejects env-var embedded in text`() {
        assertFalse(Patterns.SINGLE_REGEX.matches("prefix_\${HOST}_suffix"))
    }

    // ======================================================================
    // VALUE_REGEX — full TOML value (single or list)
    // ======================================================================

    fun `test VALUE_REGEX - single required var`() {
        assertTrue(Patterns.VALUE_REGEX.matches("\${DB_URL}"))
    }

    fun `test VALUE_REGEX - single var with default`() {
        assertTrue(Patterns.VALUE_REGEX.matches("\${DB_PORT:8080}"))
    }

    fun `test VALUE_REGEX - single var with empty default`() {
        assertTrue(Patterns.VALUE_REGEX.matches("\${ENV_VALUE:}"))
    }

    fun `test VALUE_REGEX - single-line array three elements`() {
        assertTrue(Patterns.VALUE_REGEX.matches("[ \${VAL1}, \${VAL2:c}, \${VAL3:d} ]"))
    }

    fun `test VALUE_REGEX - single-element array`() {
        assertTrue(Patterns.VALUE_REGEX.matches("[ \${ONLY} ]"))
    }

    fun `test VALUE_REGEX - array with no spaces`() {
        assertTrue(Patterns.VALUE_REGEX.matches("[\${A},\${B:x}]"))
    }

    // ------ must NOT match -------------------------------------------------

    fun `test VALUE_REGEX rejects empty var name`() {
        assertFalse(Patterns.VALUE_REGEX.matches("\${}"))
    }

    fun `test VALUE_REGEX rejects env-var embedded in plain text`() {
        assertFalse(Patterns.VALUE_REGEX.matches("prefix_\${HOST}_suffix"))
    }

    fun `test VALUE_REGEX rejects array containing a plain string`() {
        assertFalse(Patterns.VALUE_REGEX.matches("[ \${A}, literal ]"))
    }

    fun `test VALUE_REGEX rejects concatenated env-vars without list brackets`() {
        assertFalse(Patterns.VALUE_REGEX.matches("\${A}\${B}"))
    }

    // ======================================================================
    // stripInlineComment
    // ======================================================================

    fun `test stripInlineComment removes trailing hash comment`() {
        assertEquals("\${DB_PORT:8080} ", Patterns.stripInlineComment("\${DB_PORT:8080} # Optional: Defaults to 8080"))
    }

    fun `test stripInlineComment preserves hash inside default value`() {
        // ${VAR:#default} — the '#' is part of the default, must NOT be stripped
        assertEquals("\${VAR:#default}", Patterns.stripInlineComment("\${VAR:#default}"))
    }

    fun `test stripInlineComment no comment returns input unchanged`() {
        assertEquals("\${DB_URL}", Patterns.stripInlineComment("\${DB_URL}"))
    }

    fun `test stripInlineComment empty string`() {
        assertEquals("", Patterns.stripInlineComment(""))
    }

    // ======================================================================
    // isEnvVarValue — combined helper used by the suppressor
    // ======================================================================

    fun `test isEnvVarValue - required var with trailing comment`() {
        assertTrue(Patterns.isEnvVarValue("\${DB_URL} # Required: Fails if not set"))
    }

    fun `test isEnvVarValue - optional var with default and comment`() {
        assertTrue(Patterns.isEnvVarValue("\${DB_PORT:8080} # Optional: Defaults to 8080"))
    }

    fun `test isEnvVarValue - optional var with empty default and comment`() {
        assertTrue(Patterns.isEnvVarValue("\${ENV_VALUE:} # Optional: Defaults to None"))
    }

    fun `test isEnvVarValue - inline list with comments`() {
        assertTrue(Patterns.isEnvVarValue("[ \${VAL1}, \${VAL2:c}, \${VAL3:d} ]"))
    }

    fun `test isEnvVarValue rejects empty var name`() {
        assertFalse(Patterns.isEnvVarValue("\${}"))
    }

    fun `test isEnvVarValue rejects embedded env-var`() {
        assertFalse(Patterns.isEnvVarValue("prefix_\${HOST}_suffix"))
    }

    fun `test isEnvVarValue rejects plain TOML string`() {
        assertFalse(Patterns.isEnvVarValue("\"hello\""))
    }

    // ======================================================================
    // getSuppressActions — always returns empty array
    // ======================================================================

    fun `test getSuppressActions returns empty array`() {
        val actions = EnvVarInspectionSuppressor().getSuppressActions(null, "any")
        assertNotNull(actions)
        assertEquals(0, actions.size)
    }
}
