package com.ketabkhaneh.app

import androidx.compose.ui.graphics.Color
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.designsystem.DarkAcademiaColors
import com.ketabkhaneh.app.designsystem.LightParchmentColors
import org.junit.Assert.*
import org.junit.Test

class MigrationAndPdfDomainTest {

    @Test
    fun pdfBookProgressFractionComputesAndClampsAccurately() {
        val pdfBook = BookEntity(
            profileId = 1L,
            libraryId = 1L,
            title = "دفترچه فلسفه",
            format = BookFormat.PDF,
            totalPages = 120,
            currentPage = 60,
            pdfFilePath = "/data/user/0/com.ketabkhaneh.app/files/pdfs/sample.pdf",
            pdfFileSizeBytes = 2_450_000L,
            pdfOriginalFileName = "philosophy.pdf",
            pdfContentHash = "abc123"
        )
        assertEquals(0.5f, pdfBook.progressFraction, 0.001f)
        assertEquals("پی‌دی‌اف", BookFormat.PDF.labelFa)
    }

    @Test
    fun pdfBookWithZeroPagesNeverDividesByZero() {
        val emptyPagePdf = BookEntity(
            profileId = 1L,
            libraryId = 1L,
            title = "سند بدون صفحه",
            format = BookFormat.PDF,
            totalPages = 0,
            currentPage = 5
        )
        assertEquals(0f, emptyPagePdf.progressFraction, 0.001f)
    }

    @Test
    fun newProfileEntityDefaultsToNeutralEmptyAvatarAndZeroData() {
        val profile = UserProfileEntity(displayName = "سهراب")
        assertNull(profile.avatarPath)
        assertEquals("", profile.nickname)
        assertEquals(ProfilePresentationStyle.MAGICAL, profile.presentationStyle)
    }

    @Test
    fun profilePresentationStylesRoundTripIndependentlyFromThemeMode() {
        val magical = UserProfileEntity(displayName = "آرمان", presentationStyle = ProfilePresentationStyle.MAGICAL)
        val modern = UserProfileEntity(displayName = "مینا", presentationStyle = ProfilePresentationStyle.MODERN)

        assertEquals(ProfilePresentationStyle.MAGICAL, ProfilePresentationStyle.valueOf(magical.presentationStyle.name))
        assertEquals(ProfilePresentationStyle.MODERN, ProfilePresentationStyle.valueOf(modern.presentationStyle.name))
        assertNotEquals(magical.presentationStyle, modern.presentationStyle)
        assertEquals("جادویی (جلد چرمی)", ProfilePresentationStyle.MAGICAL.labelFa)
        assertEquals("مدرن (مینیمال)", ProfilePresentationStyle.MODERN.labelFa)
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.valueOf("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.valueOf("DARK"))
    }

    @Test
    fun originalLightParchmentAndDarkAcademiaPalettesArePreserved() {
        assertFalse(LightParchmentColors.isDark)
        assertEquals(Color(0xFFF3EBDD), LightParchmentColors.background)
        assertEquals(Color(0xFFFFF9EF), LightParchmentColors.surface)
        assertEquals(Color(0xFFFFFFFF), LightParchmentColors.elevatedSurface)
        assertEquals(Color(0xFF9A7540), LightParchmentColors.primaryGold)
        assertEquals(Color(0xFF30251F), LightParchmentColors.primaryText)

        assertTrue(DarkAcademiaColors.isDark)
        assertEquals(Color(0xFF17151B), DarkAcademiaColors.background)
        assertEquals(Color(0xFF211D27), DarkAcademiaColors.surface)
    }

    @Test
    fun databaseMigration1To2ExistsForPreservingUserData() {
        assertEquals(1, KetabkhanehDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, KetabkhanehDatabase.MIGRATION_1_2.endVersion)
    }
}
