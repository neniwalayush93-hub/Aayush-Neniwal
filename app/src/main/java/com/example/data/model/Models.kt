package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppStatus(val value: String) {
    PENDING("pending"),
    CHANGES_REQUESTED("changes_requested"),
    APPROVED("approved"),
    REJECTED("rejected"),
    SUSPENDED("suspended"),
    ARCHIVED("archived");

    companion object {
        fun fromValue(raw: String?): AppStatus =
            entries.firstOrNull { it.value == raw } ?: PENDING
    }
}

enum class AppSort {
    POPULAR,
    LATEST,
    RATING
}

enum class AppSizeFilter {
    ALL,
    SMALL,   // < 15 MB
    MEDIUM,  // 15..50 MB
    LARGE    // > 50 MB
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val role: String = "user",
    val bio: String = "",
    val languagePref: String = "hi",
    val themePref: String = "dark",
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeveloperProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "",
    val tagline: String = "",
    val description: String = "",
    val websiteUrl: String = "",
    val contactEmail: String = "",
    val verifiedBadge: Boolean = false,
    val appCount: Long = 0L,
    val totalDownloads: Long = 0L,
    val suspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val slug: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val iconName: String = "apps",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreApp(
    @DocumentId val id: String = "",
    val developerId: String = "",
    val developerName: String = "",
    val developerVerified: Boolean = false,
    val name: String = "",
    val shortDescription: String = "",
    val description: String = "",
    val category: String = "Tools",
    val iconUrl: String = "",
    val screenshotUrls: List<String> = emptyList(),
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val apkSizeMb: Double = 1.0,
    val minAndroidVersion: String = "Android 8.0+",
    val changelog: String = "",
    val downloadUrl: String = "",
    val privacyPolicyUrl: String = "",
    val permissionsDisclosure: List<String> = emptyList(),
    val supportContact: String = "",
    val status: String = AppStatus.PENDING.value,
    val rejectionReason: String = "",
    val featured: Boolean = false,
    val trending: Boolean = false,
    val downloadCount: Long = 0L,
    val averageRating: Double = 0.0,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun appStatus(): AppStatus = AppStatus.fromValue(status)
}

@Keep
@IgnoreExtraProperties
data class AppVersion(
    @DocumentId val id: String = "",
    val appId: String = "",
    val developerId: String = "",
    val appStatus: String = AppStatus.PENDING.value,
    val versionName: String = "1.0.0",
    val versionCode: Long = 1L,
    val apkSizeMb: Double = 1.0,
    val minAndroidVersion: String = "Android 8.0+",
    val changelog: String = "",
    val downloadUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val appId: String = "",
    val userId: String = "",
    val username: String = "",
    val userPhotoUrl: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val reportedCount: Long = 0L,
    val hidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkApp(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appName: String = "",
    val developerName: String = "",
    val category: String = "",
    val iconUrl: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null,
    @ServerTimestamp val viewedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appId: String = "",
    val appName: String = "",
    val versionName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "app",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "open",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AppFormInput(
    val name: String = "",
    val shortDescription: String = "",
    val description: String = "",
    val category: String = "Tools",
    val versionName: String = "1.0.0",
    val versionCode: Int = 1,
    val apkSizeMb: Double = 12.0,
    val minAndroidVersion: String = "Android 8.0+",
    val changelog: String = "",
    val downloadUrl: String = "",
    val iconUrl: String = "",
    val screenshotUrls: List<String> = emptyList(),
    val privacyPolicyUrl: String = "",
    val permissionsDisclosure: List<String> = emptyList(),
    val supportContact: String = ""
)

data class StoreCategorySpec(
    val slug: String,
    val nameEn: String,
    val nameHi: String
)

object AppCategories {
    val DEFAULT_CATEGORIES: List<StoreCategorySpec> = listOf(
        StoreCategorySpec("Games", "Games", "गेम्स"),
        StoreCategorySpec("Education", "Education", "शिक्षा"),
        StoreCategorySpec("Productivity", "Productivity", "उत्पादकता"),
        StoreCategorySpec("AI Tools", "AI Tools", "AI टूल्स"),
        StoreCategorySpec("Photo & Video", "Photo & Video", "फ़ोटो व वीडियो"),
        StoreCategorySpec("Social", "Social", "सोशल"),
        StoreCategorySpec("Utilities", "Utilities", "यूटिलिटीज़"),
        StoreCategorySpec("Entertainment", "Entertainment", "मनोरंजन"),
        StoreCategorySpec("Finance", "Finance", "वित्त"),
        StoreCategorySpec("Health", "Health", "स्वास्थ्य"),
        StoreCategorySpec("Tools", "Tools", "टूल्स"),
        StoreCategorySpec("Other", "Other", "अन्य")
    )

    fun localizedName(slug: String, isHindi: Boolean): String =
        localizedName(slug, if (isHindi) com.example.data.preferences.AppLanguage.HINDI else com.example.data.preferences.AppLanguage.ENGLISH)

    fun localizedName(slug: String, language: com.example.data.preferences.AppLanguage): String {
        val found = DEFAULT_CATEGORIES.firstOrNull { it.slug.equals(slug, ignoreCase = true) } ?: return slug
        return when (language) {
            com.example.data.preferences.AppLanguage.HINDI -> found.nameHi
            com.example.data.preferences.AppLanguage.MARATHI -> when (found.slug) {
                "Games" -> "खेळ"; "Education" -> "शिक्षण"; "Productivity" -> "उत्पादकता"
                "AI Tools" -> "AI साधने"; "Photo & Video" -> "फोटो व व्हिडिओ"; "Social" -> "सोशल"
                "Utilities" -> "युटिलिटीज"; "Entertainment" -> "मनोरंजन"; "Finance" -> "वित्त"
                "Health" -> "आरोग्य"; "Tools" -> "साधने"; else -> "इतर"
            }
            com.example.data.preferences.AppLanguage.BENGALI -> when (found.slug) {
                "Games" -> "গেমস"; "Education" -> "শিক্ষা"; "Productivity" -> "উৎপাদনশীলতা"
                "AI Tools" -> "AI টুলস"; "Photo & Video" -> "ছবি ও ভিডিও"; "Social" -> "সোশ্যাল"
                "Utilities" -> "ইউটিলিটি"; "Entertainment" -> "বিনোদন"; "Finance" -> "অর্থ"
                "Health" -> "স্বাস্থ্য"; "Tools" -> "টুলস"; else -> "অন্যান্য"
            }
            com.example.data.preferences.AppLanguage.TAMIL -> when (found.slug) {
                "Games" -> "விளையாட்டு"; "Education" -> "கல்வி"; "Productivity" -> "உற்பத்தித்திறன்"
                "AI Tools" -> "AI கருவிகள்"; "Photo & Video" -> "புகைப்படம் & வீடியோ"; "Social" -> "சமூகம்"
                "Utilities" -> "பயன்பாடுகள்"; "Entertainment" -> "பொழுதுபோக்கு"; "Finance" -> "நிதி"
                "Health" -> "சுகாதாரம்"; "Tools" -> "கருவிகள்"; else -> "மற்றவை"
            }
            com.example.data.preferences.AppLanguage.TELUGU -> when (found.slug) {
                "Games" -> "గేమ్స్"; "Education" -> "విద్య"; "Productivity" -> "ఉత్పాదకత"
                "AI Tools" -> "AI టూల్స్"; "Photo & Video" -> "ఫోటో & వీడియో"; "Social" -> "సోషల్"
                "Utilities" -> "యుటిలిటీస్"; "Entertainment" -> "వినోదం"; "Finance" -> "ఆర్థికం"
                "Health" -> "ఆరోగ్యం"; "Tools" -> "టూల్స్"; else -> "ఇతర"
            }
            com.example.data.preferences.AppLanguage.GUJARATI -> when (found.slug) {
                "Games" -> "ગેમ્સ"; "Education" -> "શિક્ષણ"; "Productivity" -> "ઉત્પાદકતા"
                "AI Tools" -> "AI ટૂલ્સ"; "Photo & Video" -> "ફોટો અને વિડિયો"; "Social" -> "સોશિયલ"
                "Utilities" -> "યુટિલિટીઝ"; "Entertainment" -> "મનોરંજન"; "Finance" -> "નાણાં"
                "Health" -> "આરોગ્ય"; "Tools" -> "ટૂલ્સ"; else -> "અન્ય"
            }
            com.example.data.preferences.AppLanguage.PUNJABI -> when (found.slug) {
                "Games" -> "ਗੇਮਾਂ"; "Education" -> "ਸਿੱਖਿਆ"; "Productivity" -> "ਉਤਪਾਦਕਤਾ"
                "AI Tools" -> "AI ਟੂਲ"; "Photo & Video" -> "ਫੋਟੋ ਅਤੇ ਵੀਡੀਓ"; "Social" -> "ਸੋਸ਼ਲ"
                "Utilities" -> "ਯੂਟਿਲਿਟੀਜ਼"; "Entertainment" -> "ਮਨੋਰੰਜਨ"; "Finance" -> "ਵਿੱਤ"
                "Health" -> "ਸਿਹਤ"; "Tools" -> "ਟੂਲ"; else -> "ਹੋਰ"
            }
            com.example.data.preferences.AppLanguage.SPANISH -> when (found.slug) {
                "Games" -> "Juegos"; "Education" -> "Educación"; "Productivity" -> "Productividad"
                "AI Tools" -> "Herramientas IA"; "Photo & Video" -> "Foto y Video"; "Social" -> "Social"
                "Utilities" -> "Utilidades"; "Entertainment" -> "Entretenimiento"; "Finance" -> "Finanzas"
                "Health" -> "Salud"; "Tools" -> "Herramientas"; else -> "Otros"
            }
            com.example.data.preferences.AppLanguage.FRENCH -> when (found.slug) {
                "Games" -> "Jeux"; "Education" -> "Éducation"; "Productivity" -> "Productivité"
                "AI Tools" -> "Outils IA"; "Photo & Video" -> "Photo & Vidéo"; "Social" -> "Social"
                "Utilities" -> "Utilitaires"; "Entertainment" -> "Divertissement"; "Finance" -> "Finances"
                "Health" -> "Santé"; "Tools" -> "Outils"; else -> "Autres"
            }
            com.example.data.preferences.AppLanguage.ENGLISH -> found.nameEn
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
