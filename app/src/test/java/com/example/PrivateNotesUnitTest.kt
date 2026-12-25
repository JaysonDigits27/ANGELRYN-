package com.example

import com.example.auth.SecurityCrypto
import com.example.data.DEFAULT_FORM_TEMPLATES
import com.example.data.DEFAULT_NOTE_COLLECTIONS
import com.example.data.NoteColorPreset
import com.example.data.NoteFormQuestionType
import com.example.data.NoteLockMode
import com.example.data.NotePrivacyLockStore
import com.example.data.NoteTemplateType
import com.example.data.SharedNote
import com.example.data.TRASH_RETENTION_DAYS
import com.example.data.TRASH_RETENTION_MS
import com.example.data.calculateAgeFromDateMs
import com.example.data.displayTitleOrSnippet
import com.example.data.formatNoteFormShareMessage
import com.example.data.isAgePrompt
import com.example.data.isBirthdayPrompt
import com.example.data.isLightArgb
import com.example.data.isTrashExpired
import com.example.data.parseNoteFormShareMessage
import com.example.data.parseNoteHexColorOrNull
import com.example.data.resolveNoteBgColorArgb
import com.example.data.trashDaysRemaining
import com.example.data.validatePrivateNoteInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateNotesUnitTest {

    @Test
    fun validatePrivateNoteInput_respectsTemplateLimitsAndOptionalTitle() {
        assertNotNull(validatePrivateNoteInput("", ""))
        assertNotNull(validatePrivateNoteInput("   ", "\n "))
        assertNull(validatePrivateNoteInput("Hello", ""))
        assertNull(validatePrivateNoteInput("", "Body content"))
        assertNull(validatePrivateNoteInput("", "", hasChecklistItems = true))
        assertNotNull(validatePrivateNoteInput("a".repeat(161), "ok"))

        // Sticky Note is intentionally compact (240 chars)
        assertNull(validatePrivateNoteInput("", "x".repeat(240), NoteTemplateType.STICKY_NOTE.name))
        assertNotNull(validatePrivateNoteInput("", "x".repeat(241), NoteTemplateType.STICKY_NOTE.name))

        // Paper allows up to 20,000 chars
        assertNull(validatePrivateNoteInput("ok", "b".repeat(15_000), NoteTemplateType.LINED_PAPER.name))
        assertNotNull(validatePrivateNoteInput("ok", "b".repeat(20_001), NoteTemplateType.LINED_PAPER.name))

        // Book / Libro allows up to 50,000 chars
        assertNull(validatePrivateNoteInput("Chapter 1", "c".repeat(45_000), NoteTemplateType.BOOK.name))
        assertNotNull(validatePrivateNoteInput("Chapter 1", "c".repeat(50_001), NoteTemplateType.BOOK.name))
    }

    @Test
    fun displayTitleOrSnippet_usesFirstBodyLineWhenTitleBlank() {
        assertEquals("My Title", displayTitleOrSnippet("My Title", "Some content"))
        assertEquals("First real line", displayTitleOrSnippet("", "\n  First real line \nSecond line"))
        assertEquals("Untitled note", displayTitleOrSnippet("   ", "   "))
    }

    @Test
    fun noteFormShareMessage_roundTripsAndRejectsMalformed() {
        val msg = formatNoteFormShareMessage("nf_abc123_45", "Poetry Survey")
        val parsed = parseNoteFormShareMessage(msg)
        assertNotNull(parsed)
        assertEquals("nf_abc123_45", parsed?.first)
        assertEquals("Poetry Survey", parsed?.second)

        assertNull(parseNoteFormShareMessage("Hello world"))
        assertNull(parseNoteFormShareMessage("[[ANGELRYN_FORM:bad id!]] Title"))
        assertNull(parseNoteFormShareMessage("[[ANGELRYN_FORM:]] Title"))
    }

    @Test
    fun hexColorParsingAndLuminance_handlesValidAndInvalidHex() {
        assertEquals(0xFFFFF3A1L, parseNoteHexColorOrNull("#FFF3A1"))
        assertEquals(0xFFE9D5FFL, parseNoteHexColorOrNull("e9d5ff"))
        assertEquals(0x80112233L, parseNoteHexColorOrNull("#80112233"))
        assertNull(parseNoteHexColorOrNull("#123"))
        assertNull(parseNoteHexColorOrNull("not-a-color"))

        assertTrue(isLightArgb(0xFFFFFFFFL))
        assertTrue(isLightArgb(NoteColorPreset.YELLOW.bgHex))
        assertFalse(isLightArgb(NoteColorPreset.BLACK.bgHex))

        assertEquals(NoteColorPreset.CUSTOM.bgHex, resolveNoteBgColorArgb(NoteColorPreset.CUSTOM.name, "bad"))
        assertEquals(0xFF0F172AL, resolveNoteBgColorArgb(NoteColorPreset.CUSTOM.name, "#0F172A"))
    }

    @Test
    fun sharedNote_enforcesViewOnlyVsCollaborativeEditPermissions() {
        val shared = SharedNote(
            id = "share_1",
            originalNoteId = "note_1",
            ownerId = "owner_uid",
            recipientIds = listOf("friend_view", "friend_edit"),
            editorIds = listOf("friend_edit"),
            title = "Collab Note",
            body = "Live update"
        )
        assertTrue(shared.canUserEditOriginal("owner_uid"))
        assertTrue(shared.canUserEditContent("owner_uid"))
        assertTrue(shared.canUserDeleteOriginal("owner_uid"))
        assertFalse(shared.isReadOnlyFor("owner_uid"))

        // View-only friend cannot edit or delete
        assertFalse(shared.canUserEditOriginal("friend_view"))
        assertFalse(shared.canUserEditContent("friend_view"))
        assertFalse(shared.canUserDeleteOriginal("friend_view"))
        assertTrue(shared.isReadOnlyFor("friend_view"))

        // Granted editor can co-edit content, but still cannot delete original
        assertFalse(shared.canUserEditOriginal("friend_edit"))
        assertTrue(shared.canUserEditContent("friend_edit"))
        assertFalse(shared.canUserDeleteOriginal("friend_edit"))
        assertFalse(shared.isReadOnlyFor("friend_edit"))

        assertTrue(shared.isReadOnlyFor("stranger"))
    }

    @Test
    fun defaultNoteCollections_containsNineUniqueEntries() {
        assertEquals(9, DEFAULT_NOTE_COLLECTIONS.size)
        assertEquals(9, DEFAULT_NOTE_COLLECTIONS.map { it.id }.toSet().size)
        assertEquals(9, DEFAULT_NOTE_COLLECTIONS.map { it.name }.toSet().size)
    }

    @Test
    fun lockValidationAndCrypto_supportsPinPasswordAndPattern() {
        assertNotNull(NotePrivacyLockStore.validateLockSecret(NoteLockMode.PASSWORD, "123"))
        assertNull(NotePrivacyLockStore.validateLockSecret(NoteLockMode.PASSWORD, "secret123"))

        assertNotNull(NotePrivacyLockStore.validateLockSecret(NoteLockMode.PATTERN, "0,1,2"))
        assertNotNull(NotePrivacyLockStore.validateLockSecret(NoteLockMode.PATTERN, "0,0,1,1"))
        assertNull(NotePrivacyLockStore.validateLockSecret(NoteLockMode.PATTERN, "0,1,4,7"))

        val secretHash = SecurityCrypto.hashSecret("0,1,4,7")
        assertNotEquals("0,1,4,7", secretHash.hashHex)
        assertTrue(SecurityCrypto.verifySecret("0,1,4,7", secretHash.hashHex, secretHash.saltHex))
        assertFalse(SecurityCrypto.verifySecret("0,1,2,3", secretHash.hashHex, secretHash.saltHex))
    }

    @Test
    fun trashCountdownAndExpiry_tracks30DayGracePeriodAccurately() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_760_000_000_000L

        assertEquals(TRASH_RETENTION_DAYS, trashDaysRemaining(now, now))
        assertEquals(20, trashDaysRemaining(now - 10L * dayMs, now))
        assertEquals(1, trashDaysRemaining(now - 29L * dayMs, now))
        assertEquals(0, trashDaysRemaining(now - 30L * dayMs, now))
        assertEquals(0, trashDaysRemaining(now - 40L * dayMs, now))

        assertFalse(isTrashExpired(0L, now))
        assertFalse(isTrashExpired(now - 29L * dayMs, now))
        assertTrue(isTrashExpired(now - TRASH_RETENTION_MS, now))
        assertTrue(isTrashExpired(now - 35L * dayMs, now))
    }

    @Test
    fun formQuestionTypesTemplatesAndAgeHelpers_workCorrectly() {
        assertEquals(NoteFormQuestionType.NUMBER_PICKER, NoteFormQuestionType.fromRaw("NUMBER_PICKER"))
        assertEquals(NoteFormQuestionType.DATE_PICKER, NoteFormQuestionType.fromRaw("DATE_PICKER"))
        assertEquals(NoteFormQuestionType.DROPDOWN, NoteFormQuestionType.fromRaw("DROPDOWN"))
        assertEquals(NoteFormQuestionType.YES_NO, NoteFormQuestionType.fromRaw("YES_NO"))

        assertTrue(DEFAULT_FORM_TEMPLATES.any { it.id == "member_bio" })
        assertTrue(isAgePrompt("What is your age?"))
        assertTrue(isAgePrompt("Edad mo?"))
        assertTrue(isBirthdayPrompt("Your Birthday"))
        assertTrue(isBirthdayPrompt("Kaarawan"))

        val dob = java.util.Calendar.getInstance().apply { set(2000, java.util.Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
        val ref = java.util.Calendar.getInstance().apply { set(2026, java.util.Calendar.JUNE, 15, 0, 0, 0) }.timeInMillis
        assertEquals(26, calculateAgeFromDateMs(dob, ref))
    }
}
