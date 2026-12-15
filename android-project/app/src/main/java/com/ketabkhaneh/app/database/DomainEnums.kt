package com.ketabkhaneh.app.database

import kotlinx.serialization.Serializable

enum class BookFormat(val labelFa: String) {
    PRINTED("چاپی"),
    EBOOK("الکترونیک"),
    AUDIOBOOK("صوتی"),
    PDF("پی‌دی‌اف")
}

enum class ReadingStatus(val labelFa: String) {
    NOT_STARTED("شروع نشده"),
    CURRENTLY_READING("در حال مطالعه"),
    PAUSED("متوقف‌شده"),
    WAITING_TO_RESUME("در انتظار ادامه"),
    ABANDONED("نیمه‌تمام رهاشده"),
    PERMANENTLY_SET_ASIDE("کنار گذاشته‌شده"),
    COMPLETED("تمام شده")
}

enum class NoteType(val labelFa: String) {
    PERSONAL_NOTE("یادداشت شخصی"),
    FAVORITE_QUOTATION("نقل‌قول محبوب"),
    IDEA_REFLECTION("ایده و برداشت"),
    REVIEW("نقد و بررسی")
}

enum class GoalType(val labelFa: String, val unitFa: String) {
    DAILY_PAGES("صفحات روزانه", "صفحه"),
    DAILY_MINUTES("زمان مطالعه روزانه", "دقیقه"),
    WEEKLY_BOOKS("کتاب‌های هفتگی", "کتاب"),
    MONTHLY_BOOKS("کتاب‌های ماهانه", "کتاب"),
    ANNUAL_BOOKS("کتاب‌های سالانه", "کتاب"),
    CUSTOM("هدف سفارشی", "واحد")
}

enum class ProfilePresentationStyle(val labelFa: String) {
    MAGICAL("جادویی (جلد چرمی)"),
    MODERN("مدرن (مینیمال)")
}

enum class AureliusMode(val labelFa: String) {
    DISABLED("غیرفعال"),
    ON_DEMAND("فقط در صورت درخواست"),
    OCCASIONAL("پیشنهادهای گاه‌به‌گاه")
}

enum class AureliusPersonality(val labelFa: String) {
    WISE("حکیم و فرزانه"),
    FRIENDLY("صمیمی و گرم"),
    PROFESSIONAL("حرفه‌ای و دقیق"),
    MOTIVATIONAL("انگیزه‌بخش"),
    ADAPTIVE("تطبیق‌پذیر")
}

enum class LibraryViewMode(val labelFa: String) {
    GRID("شبکه‌ای"),
    LIST("فهرستی"),
    SHELF("قفسه‌ای")
}

@Serializable
enum class AppThemeMode(val labelFa: String) {
    DARK("تاریک"),
    LIGHT("روشن")
}

@Serializable
enum class ReadingWorld(
    val titleFa: String,
    val subtitleFa: String,
    val badgeFa: String
) {
    MAGICAL_LIBRARY(
        titleFa = "کتابخانه جادویی",
        subtitleFa = "تالار کهن با قفسه‌های بلند چوبی و نور شمع طلایی",
        badgeFa = "نور شمع"
    ),
    RAINY_READING_ROOM(
        titleFa = "اتاق مطالعه بارانی",
        subtitleFa = "پنجره بارانی رو به ابرهای مه‌آلود و نور گرم کهربایی",
        badgeFa = "بارانی"
    ),
    CLASSIC_STUDY(
        titleFa = "مطالعه‌گاه کلاسیک",
        subtitleFa = "میز بلوط کهن، صندلی چرمی و چراغ مطالعه دانشگاهی",
        badgeFa = "کلاسیک"
    ),
    NIGHT_OBSERVATORY(
        titleFa = "رصدخانه شب",
        subtitleFa = "گنبد شیشه‌ای پرستاره، نیلی نیمه‌شب و تلسکوپ برنجی",
        badgeFa = "کیهانی"
    )
}

@Serializable
enum class AmbientSoundId(
    val titleFa: String,
    val descriptionFa: String
) {
    LIBRARY_QUIET("هوای آرام کتابخانه", "سکوت گرم و طنین چوبی فضا"),
    RAIN("باران", "بارش پیوسته باران روی شیشه"),
    THUNDER("رعد دوردست", "غرش ملایم و دوردست ابرها"),
    FIREPLACE("شومینه", "گرمای آتش و ترق‌تروق هیزم"),
    WIND("نسیم و باد", "وزش آرام باد شبانه"),
    PAGE_TURN("ورق‌زدن کتاب", "صدای نرم ورق‌خوردن کاغذ"),
    CLOCK_TICK("تیک‌تاک ساعت", "ضرب‌آهنگ آرام ساعت کلاسیک"),
    INSTRUMENTAL("نوای آرام بی‌کلام", "هارمونی ملایم و اصیل محیطی")
}

@Serializable
enum class AnimationIntensity(
    val labelFa: String,
    val scale: Float
) {
    OFF("خاموش", 0f),
    SUBTLE("ملایم", 0.55f),
    FULL("کامل", 1.0f)
}

@Serializable
enum class EnvironmentTimePhase(val labelFa: String) {
    DAY("روز"),
    EVENING("عصر"),
    NIGHT("شب")
}
