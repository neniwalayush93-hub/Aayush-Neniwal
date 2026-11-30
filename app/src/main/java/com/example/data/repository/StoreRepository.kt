package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.InputSanitizer
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppFormInput
import com.example.data.model.AppReview
import com.example.data.model.AppStatus
import com.example.data.model.AppVersion
import com.example.data.model.BookmarkApp
import com.example.data.model.CategoryItem
import com.example.data.model.DeveloperProfile
import com.example.data.model.DownloadEvent
import com.example.data.model.ModerationLog
import com.example.data.model.ReportItem
import com.example.data.model.StoreApp
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "neniwalayush93@gmail.com"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, expectedUid: String? = null): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- User Profile & Admin Role ---

    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<UserProfile> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                Result.success(profile)
            } else {
                val rawName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "User"
                val handleBase = (firebaseUser.email?.substringBefore("@") ?: rawName)
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .ifBlank { "user_${uid.take(5)}" }
                    .take(30)
                val username = if (handleBase.length < 2) "user_${uid.take(4)}" else handleBase
                val photoUrl = firebaseUser.photoUrl?.toString()?.take(500).orEmpty()
                val email = firebaseUser.email.orEmpty().take(150)

                val payload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to rawName.take(80),
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "role" to "user",
                    "bio" to "",
                    "languagePref" to "hi",
                    "themePref" to "dark",
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val created = docRef.get().await().toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid, username = username, displayName = rawName)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    suspend fun checkIsAdmin(firebaseUser: FirebaseUser): Boolean {
        val uid = firebaseUser.uid
        val isBootstrapEmail = firebaseUser.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) &&
            firebaseUser.isEmailVerified
        if (isBootstrapEmail) {
            // Best-effort ensure admins/{uid} exists for record keeping
            try {
                val adminRef = db.collection("admins").document(uid)
                val snap = adminRef.get().await()
                if (!snap.exists()) {
                    adminRef.set(
                        mapOf(
                            "adminUid" to uid,
                            "email" to (firebaseUser.email ?: BOOTSTRAP_ADMIN_EMAIL),
                            "grantedBy" to "bootstrap",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Email claim alone already grants admin in firestore.rules
            }
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        username: String,
        displayName: String,
        bio: String,
        languagePref: String,
        themePref: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanUsername = InputSanitizer.sanitizePlainText(username)
            val cleanDisplayName = InputSanitizer.sanitizePlainText(displayName)
            val cleanBio = InputSanitizer.sanitizePlainText(bio)
            require(cleanUsername.length in 2..40) { "Username must be 2 to 40 characters" }
            require(cleanDisplayName.length in 1..80) { "Display name must be 1 to 80 characters" }
            require(cleanBio.length <= 300) { "Bio max 300 characters" }

            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanUsername,
                    "displayName" to cleanDisplayName,
                    "bio" to cleanBio,
                    "languagePref" to if (languagePref in com.example.data.preferences.AppLanguage.ALL_CODES) languagePref else "hi",
                    "themePref" to if (themePref == "light") "light" else "dark",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(uid: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val favs = db.collection("users").document(uid).collection("favorites").get().await()
            val recents = db.collection("users").document(uid).collection("recent_views").get().await()
            val batch = db.batch()
            favs.documents.forEach { batch.delete(it.reference) }
            recents.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("users").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Public Catalog ---

    fun observeApprovedApps(): Flow<List<StoreApp>> = flow {
        requireUserId()
        val path = "apps"
        emitAll(
            db.collection("apps")
                .whereEqualTo("status", AppStatus.APPROVED.value)
                .snapshots()
                .map { snap -> snap.toObjects(StoreApp::class.java, ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path)
        )
    }

    fun observeApp(appId: String): Flow<StoreApp?> = flow {
        requireUserId()
        val path = "apps/$appId"
        emitAll(
            db.collection("apps").document(appId)
                .snapshots()
                .map { it.toObject(StoreApp::class.java, ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, path)
        )
    }

    fun observeAppVersions(appId: String, includeUnapprovedForOwner: Boolean = false): Flow<List<AppVersion>> = flow {
        val uid = requireUserId()
        val path = "apps/$appId/versions"
        val query = if (includeUnapprovedForOwner) {
            db.collection("apps").document(appId).collection("versions")
                .whereEqualTo("developerId", uid)
        } else {
            db.collection("apps").document(appId).collection("versions")
                .whereEqualTo("appStatus", AppStatus.APPROVED.value)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AppVersion::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.versionCode }
                }
                .handleStreamErrors(OperationType.LIST, path)
        )
    }

    fun observeAppReviews(appId: String): Flow<List<AppReview>> = flow {
        requireUserId()
        val path = "apps/$appId/reviews"
        emitAll(
            db.collection("apps").document(appId).collection("reviews")
                .whereEqualTo("hidden", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppReview::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path)
        )
    }

    fun observeCategories(): Flow<List<CategoryItem>> = flow {
        requireUserId()
        val path = "categories"
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CategoryItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .handleStreamErrors(OperationType.LIST, path)
        )
    }

    fun observeDeveloperProfile(developerId: String): Flow<DeveloperProfile?> = flow {
        requireUserId()
        val path = "developers/$developerId"
        emitAll(
            db.collection("developers").document(developerId)
                .snapshots()
                .map { it.toObject(DeveloperProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, path)
        )
    }

    // --- Favorites & Recently Viewed ---

    fun observeFavorites(uid: String): Flow<List<BookmarkApp>> = flow {
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookmarkApp::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.addedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeRecentViews(uid: String): Flow<List<BookmarkApp>> = flow {
        val path = "users/$uid/recent_views"
        emitAll(
            db.collection("users").document(uid).collection("recent_views")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookmarkApp::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewedAt?.seconds ?: 0L }
                        .take(15)
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun toggleFavorite(uid: String, app: StoreApp, currentlyFavorite: Boolean): Result<Boolean> {
        val path = "users/$uid/favorites/${app.id}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val ref = db.collection("users").document(uid).collection("favorites").document(app.id)
            if (currentlyFavorite) {
                ref.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "appId" to app.id,
                    "appName" to app.name.take(80),
                    "developerName" to app.developerName.take(60),
                    "category" to app.category.take(40),
                    "iconUrl" to app.iconUrl.take(600),
                    "addedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordRecentView(uid: String, app: StoreApp): Result<Unit> {
        val path = "users/$uid/recent_views/${app.id}"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val payload = mapOf(
                "appId" to app.id,
                "appName" to app.name.take(80),
                "developerName" to app.developerName.take(60),
                "category" to app.category.take(40),
                "iconUrl" to app.iconUrl.take(600),
                "viewedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("recent_views").document(app.id)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Download Click Counter (Abuse-Resistant Daily Deduplication) ---

    suspend fun recordDownloadClick(uid: String, app: StoreApp): Result<Boolean> {
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val eventId = InputSanitizer.toSafeDocumentId("${app.id}_${uid}_$dayKey")
        val eventPath = "download_events/$eventId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            require(app.status == AppStatus.APPROVED.value) { "Only approved apps can be downloaded" }

            val eventRef = db.collection("download_events").document(eventId)
            val existing = eventRef.get().await()
            if (existing.exists()) {
                // Already counted today for this user + app; still allow opening the APK link
                return Result.success(false)
            }

            val batch = db.batch()
            batch.set(
                eventRef,
                mapOf(
                    "userId" to uid,
                    "appId" to app.id,
                    "appName" to app.name.take(80),
                    "versionName" to app.versionName.take(30),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("apps").document(app.id),
                mapOf("downloadCount" to FieldValue.increment(1L))
            )
            batch.update(
                db.collection("developers").document(app.developerId),
                mapOf("totalDownloads" to FieldValue.increment(1L))
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, eventPath)
            Result.failure(e)
        }
    }

    // --- Reviews & Ratings (1 active review per user per app + recalculation) ---

    suspend fun submitOrUpdateReview(
        uid: String,
        user: UserProfile?,
        app: StoreApp,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val reviewPath = "apps/${app.id}/reviews/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanComment = InputSanitizer.sanitizePlainText(comment)
            require(rating in 1..5) { "Rating must be 1 to 5" }
            require(cleanComment.length in 2..1000) { "Review comment must be 2 to 1000 characters" }

            val appRef = db.collection("apps").document(app.id)
            val reviewRef = appRef.collection("reviews").document(uid)
            val existingReviews = appRef.collection("reviews")
                .whereEqualTo("hidden", false)
                .get().await()
                .toObjects(AppReview::class.java)

            val prevReview = existingReviews.firstOrNull { it.userId == uid }
            val otherReviews = existingReviews.filter { it.userId != uid }
            val newCount = otherReviews.size + 1
            val newAvg = if (newCount > 0) {
                (otherReviews.sumOf { it.rating } + rating).toDouble() / newCount
            } else {
                0.0
            }

            val displayUsername = (user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.username?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.displayName
                ?: "User").take(60)
            val photoUrl = (user?.photoUrl?.takeIf { it.isNotBlank() }
                ?: auth.currentUser?.photoUrl?.toString().orEmpty()).take(600)

            val batch = db.batch()
            if (prevReview == null) {
                val payload = mapOf(
                    "appId" to app.id,
                    "userId" to uid,
                    "username" to displayUsername,
                    "userPhotoUrl" to photoUrl,
                    "rating" to rating.toLong(),
                    "comment" to cleanComment,
                    "reportedCount" to 0L,
                    "hidden" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(reviewRef, payload)
            } else {
                batch.update(
                    reviewRef,
                    mapOf(
                        "rating" to rating.toLong(),
                        "comment" to cleanComment,
                        "username" to displayUsername,
                        "userPhotoUrl" to photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                appRef,
                mapOf(
                    "averageRating" to newAvg,
                    "reviewCount" to newCount.toLong()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reviewPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(uid: String, appId: String): Result<Unit> {
        val reviewPath = "apps/$appId/reviews/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val appRef = db.collection("apps").document(appId)
            val reviewRef = appRef.collection("reviews").document(uid)
            val existingReviews = appRef.collection("reviews")
                .whereEqualTo("hidden", false)
                .get().await()
                .toObjects(AppReview::class.java)
            val remaining = existingReviews.filter { it.userId != uid }
            val newCount = remaining.size
            val newAvg = if (newCount > 0) remaining.sumOf { it.rating }.toDouble() / newCount else 0.0

            val batch = db.batch()
            batch.delete(reviewRef)
            batch.update(
                appRef,
                mapOf(
                    "averageRating" to newAvg,
                    "reviewCount" to newCount.toLong()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, reviewPath)
            Result.failure(e)
        }
    }

    suspend fun reportReview(appId: String, reviewUserId: String, reporterName: String, reason: String): Result<Unit> {
        val uid = requireUserId()
        val reportRef = db.collection("reports").document()
        val reviewRef = db.collection("apps").document(appId).collection("reviews").document(reviewUserId)
        return try {
            val batch = db.batch()
            batch.update(reviewRef, mapOf("reportedCount" to FieldValue.increment(1L)))
            batch.set(
                reportRef,
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporterName.take(80),
                    "targetType" to "review",
                    "targetId" to "${appId}_$reviewUserId".take(128),
                    "targetTitle" to "Review on app $appId".take(120),
                    "reason" to InputSanitizer.sanitizePlainText(reason).take(100),
                    "details" to "Reported user review by $reviewUserId on app $appId".take(1500),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reportRef.path)
            Result.failure(e)
        }
    }

    // --- Reports, Contact & User History ---

    suspend fun submitReport(
        uid: String,
        reporterName: String,
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val docRef = db.collection("reports").document()
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanReason = InputSanitizer.sanitizePlainText(reason)
            val cleanDetails = InputSanitizer.sanitizePlainText(details)
            require(cleanReason.length in 2..100) { "Reason must be 2 to 100 chars" }
            require(cleanDetails.length in 5..1500) { "Details must be 5 to 1500 chars" }

            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporterName.ifBlank { "User" }.take(80),
                    "targetType" to targetType,
                    "targetId" to InputSanitizer.toSafeDocumentId(targetId).ifBlank { "general" },
                    "targetTitle" to InputSanitizer.sanitizePlainText(targetTitle).take(120),
                    "reason" to cleanReason,
                    "details" to cleanDetails,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserReports(uid: String): Flow<List<ReportItem>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserDownloads(uid: String): Flow<List<DownloadEvent>> = flow {
        val path = "download_events"
        emitAll(
            db.collection("download_events")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DownloadEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    // --- Developer Portal ---

    suspend fun registerDeveloper(
        uid: String,
        studioName: String,
        tagline: String,
        description: String,
        websiteUrl: String,
        contactEmail: String
    ): Result<Unit> {
        val devPath = "developers/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanStudio = InputSanitizer.sanitizePlainText(studioName)
            val cleanTagline = InputSanitizer.sanitizePlainText(tagline)
            val cleanDesc = InputSanitizer.sanitizePlainText(description)
            val cleanWeb = websiteUrl.trim()
            val cleanEmail = contactEmail.trim()

            require(cleanStudio.length in 2..60) { "Studio name must be 2–60 chars" }
            require(cleanTagline.length <= 140) { "Tagline max 140 chars" }
            require(cleanDesc.length <= 1200) { "Description max 1200 chars" }
            if (cleanWeb.isNotEmpty()) {
                require(InputSanitizer.isSafeHttpsUrl(cleanWeb)) { "Website must be a valid https:// URL" }
            }

            val batch = db.batch()
            val devPayload = mapOf(
                "userId" to uid,
                "studioName" to cleanStudio,
                "tagline" to cleanTagline,
                "description" to cleanDesc,
                "websiteUrl" to cleanWeb.take(300),
                "contactEmail" to cleanEmail.take(120),
                "verifiedBadge" to false,
                "appCount" to 0L,
                "totalDownloads" to 0L,
                "suspended" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(db.collection("developers").document(uid), devPayload)
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "role" to "developer",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, devPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeveloperProfile(
        uid: String,
        studioName: String,
        tagline: String,
        description: String,
        websiteUrl: String,
        contactEmail: String
    ): Result<Unit> {
        val devPath = "developers/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val cleanStudio = InputSanitizer.sanitizePlainText(studioName)
            val cleanWeb = websiteUrl.trim()
            require(cleanStudio.length in 2..60) { "Studio name must be 2–60 chars" }
            if (cleanWeb.isNotEmpty()) {
                require(InputSanitizer.isSafeHttpsUrl(cleanWeb)) { "Website must be a valid https:// URL" }
            }
            db.collection("developers").document(uid).update(
                mapOf(
                    "studioName" to cleanStudio,
                    "tagline" to InputSanitizer.sanitizePlainText(tagline).take(140),
                    "description" to InputSanitizer.sanitizePlainText(description).take(1200),
                    "websiteUrl" to cleanWeb.take(300),
                    "contactEmail" to contactEmail.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, devPath)
            Result.failure(e)
        }
    }

    fun observeDeveloperApps(uid: String): Flow<List<StoreApp>> = flow {
        val path = "apps"
        emitAll(
            db.collection("apps")
                .whereEqualTo("developerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoreApp::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun submitNewApp(uid: String, devProfile: DeveloperProfile, form: AppFormInput): Result<String> {
        val appRef = db.collection("apps").document()
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            validateAppForm(form)

            val versionRef = appRef.collection("versions").document()
            val batch = db.batch()
            val appPayload = mapOf(
                "developerId" to uid,
                "developerName" to devProfile.studioName.take(60),
                "developerVerified" to devProfile.verifiedBadge,
                "name" to InputSanitizer.sanitizePlainText(form.name).take(60),
                "shortDescription" to InputSanitizer.sanitizePlainText(form.shortDescription).take(160),
                "description" to InputSanitizer.sanitizePlainText(form.description).take(4000),
                "category" to form.category.take(40),
                "iconUrl" to form.iconUrl.trim().take(600),
                "screenshotUrls" to form.screenshotUrls.take(8),
                "versionName" to form.versionName.trim().take(30),
                "versionCode" to form.versionCode.toLong(),
                "apkSizeMb" to form.apkSizeMb,
                "minAndroidVersion" to form.minAndroidVersion.trim().take(30),
                "changelog" to InputSanitizer.sanitizePlainText(form.changelog).take(1500),
                "downloadUrl" to form.downloadUrl.trim().take(600),
                "privacyPolicyUrl" to form.privacyPolicyUrl.trim().take(600),
                "permissionsDisclosure" to form.permissionsDisclosure.take(20),
                "supportContact" to InputSanitizer.sanitizePlainText(form.supportContact).take(150),
                "status" to AppStatus.PENDING.value,
                "featured" to false,
                "trending" to false,
                "downloadCount" to 0L,
                "averageRating" to 0.0,
                "reviewCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val versionPayload = mapOf(
                "appId" to appRef.id,
                "developerId" to uid,
                "appStatus" to AppStatus.PENDING.value,
                "versionName" to form.versionName.trim().take(30),
                "versionCode" to form.versionCode.toLong(),
                "apkSizeMb" to form.apkSizeMb,
                "minAndroidVersion" to form.minAndroidVersion.trim().take(30),
                "changelog" to InputSanitizer.sanitizePlainText(form.changelog).take(1500),
                "downloadUrl" to form.downloadUrl.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            batch.set(appRef, appPayload)
            batch.set(versionRef, versionPayload)
            batch.update(
                db.collection("developers").document(uid),
                mapOf(
                    "appCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(appRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, appRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAppListing(
        uid: String,
        appId: String,
        devProfile: DeveloperProfile,
        form: AppFormInput,
        addNewVersionEntry: Boolean
    ): Result<Unit> {
        val appPath = "apps/$appId"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            validateAppForm(form)

            val appRef = db.collection("apps").document(appId)
            val batch = db.batch()
            batch.update(
                appRef,
                mapOf(
                    "name" to InputSanitizer.sanitizePlainText(form.name).take(60),
                    "shortDescription" to InputSanitizer.sanitizePlainText(form.shortDescription).take(160),
                    "description" to InputSanitizer.sanitizePlainText(form.description).take(4000),
                    "category" to form.category.take(40),
                    "iconUrl" to form.iconUrl.trim().take(600),
                    "screenshotUrls" to form.screenshotUrls.take(8),
                    "versionName" to form.versionName.trim().take(30),
                    "versionCode" to form.versionCode.toLong(),
                    "apkSizeMb" to form.apkSizeMb,
                    "minAndroidVersion" to form.minAndroidVersion.trim().take(30),
                    "changelog" to InputSanitizer.sanitizePlainText(form.changelog).take(1500),
                    "downloadUrl" to form.downloadUrl.trim().take(600),
                    "privacyPolicyUrl" to form.privacyPolicyUrl.trim().take(600),
                    "permissionsDisclosure" to form.permissionsDisclosure.take(20),
                    "supportContact" to InputSanitizer.sanitizePlainText(form.supportContact).take(150),
                    "developerName" to devProfile.studioName.take(60),
                    "status" to AppStatus.PENDING.value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (addNewVersionEntry) {
                val versionRef = appRef.collection("versions").document()
                batch.set(
                    versionRef,
                    mapOf(
                        "appId" to appId,
                        "developerId" to uid,
                        "appStatus" to AppStatus.PENDING.value,
                        "versionName" to form.versionName.trim().take(30),
                        "versionCode" to form.versionCode.toLong(),
                        "apkSizeMb" to form.apkSizeMb,
                        "minAndroidVersion" to form.minAndroidVersion.trim().take(30),
                        "changelog" to InputSanitizer.sanitizePlainText(form.changelog).take(1500),
                        "downloadUrl" to form.downloadUrl.trim().take(600),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, appPath)
            Result.failure(e)
        }
    }

    suspend fun archiveApp(uid: String, appId: String): Result<Unit> {
        val path = "apps/$appId"
        return try {
            requireUserId()
            db.collection("apps").document(appId).update(
                mapOf(
                    "status" to AppStatus.ARCHIVED.value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteApp(uid: String, appId: String): Result<Unit> {
        val path = "apps/$appId"
        return try {
            requireUserId()
            db.collection("apps").document(appId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun validateAppForm(form: AppFormInput) {
        val cleanName = InputSanitizer.sanitizePlainText(form.name)
        val cleanShort = InputSanitizer.sanitizePlainText(form.shortDescription)
        val cleanFull = InputSanitizer.sanitizePlainText(form.description)
        require(cleanName.length in 2..60) { "App name must be 2–60 chars" }
        require(cleanShort.length in 10..160) { "Short description must be 10–160 chars" }
        require(cleanFull.length in 20..4000) { "Full description must be 20–4000 chars" }
        require(form.versionName.trim().length in 1..30) { "Version name is required" }
        require(form.versionCode >= 1) { "Version code must be >= 1" }
        require(form.apkSizeMb > 0.0 && form.apkSizeMb <= 4096.0) { "APK size must be 0.1 to 4096 MB" }
        require(InputSanitizer.isSafeHttpsUrl(form.downloadUrl)) { "Download URL must start with https://" }
        if (form.privacyPolicyUrl.isNotBlank()) {
            require(InputSanitizer.isSafeHttpsUrl(form.privacyPolicyUrl)) { "Privacy policy URL must start with https://" }
        }
    }

    // --- Admin Panel Operations (Role-enforced in Firestore Rules) ---

    fun observeAllAppsAdmin(): Flow<List<StoreApp>> = flow {
        requireUserId()
        emitAll(
            db.collection("apps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoreApp::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "apps")
        )
    }

    fun observeAllReportsAdmin(): Flow<List<ReportItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "reports")
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "users")
        )
    }

    fun observeAllDevelopersAdmin(): Flow<List<DeveloperProfile>> = flow {
        requireUserId()
        emitAll(
            db.collection("developers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeveloperProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "developers")
        )
    }

    fun observeAllDownloadsAdmin(): Flow<List<DownloadEvent>> = flow {
        requireUserId()
        emitAll(
            db.collection("download_events")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DownloadEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleStreamErrors(OperationType.LIST, "download_events")
        )
    }

    fun observeModerationLogsAdmin(): Flow<List<ModerationLog>> = flow {
        requireUserId()
        emitAll(
            db.collection("moderation_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ModerationLog::class.java, ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "moderation_logs")
        )
    }

    suspend fun moderateApp(
        adminUid: String,
        adminEmail: String,
        app: StoreApp,
        newStatus: AppStatus,
        reason: String
    ): Result<Unit> {
        val appRef = db.collection("apps").document(app.id)
        return try {
            requireUserId()
            val cleanReason = InputSanitizer.sanitizePlainText(reason).take(500)
            val versionsSnap = appRef.collection("versions").get().await()
            val batch = db.batch()
            batch.update(
                appRef,
                mapOf(
                    "status" to newStatus.value,
                    "rejectionReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            versionsSnap.documents.forEach { vDoc ->
                batch.update(vDoc.reference, mapOf("appStatus" to newStatus.value))
            }
            val logRef = db.collection("moderation_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to "app_${newStatus.value}",
                    "targetType" to "app",
                    "targetId" to app.id,
                    "targetName" to app.name.take(120),
                    "reason" to cleanReason,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, appRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleAppFlags(
        adminUid: String,
        adminEmail: String,
        app: StoreApp,
        featured: Boolean,
        trending: Boolean
    ): Result<Unit> {
        val appRef = db.collection("apps").document(app.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                appRef,
                mapOf(
                    "featured" to featured,
                    "trending" to trending,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("moderation_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to "update_highlights",
                    "targetType" to "app",
                    "targetId" to app.id,
                    "targetName" to app.name.take(120),
                    "reason" to "featured=$featured, trending=$trending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, appRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserSuspended(
        adminUid: String,
        adminEmail: String,
        targetUser: UserProfile,
        suspended: Boolean
    ): Result<Unit> {
        val userRef = db.collection("users").document(targetUser.userId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("moderation_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to if (suspended) "suspend_user" else "unsuspend_user",
                    "targetType" to "user",
                    "targetId" to targetUser.userId,
                    "targetName" to targetUser.displayName.take(120),
                    "reason" to if (suspended) "Suspended by admin" else "Restored by admin",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleDeveloperVerified(
        adminUid: String,
        adminEmail: String,
        dev: DeveloperProfile,
        verified: Boolean
    ): Result<Unit> {
        val devRef = db.collection("developers").document(dev.userId)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                devRef,
                mapOf(
                    "verifiedBadge" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("moderation_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to if (verified) "verify_developer" else "unverify_developer",
                    "targetType" to "developer",
                    "targetId" to dev.userId,
                    "targetName" to dev.studioName.take(120),
                    "reason" to "verifiedBadge=$verified",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, devRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        adminUid: String,
        adminEmail: String,
        report: ReportItem,
        newStatus: String,
        adminNote: String
    ): Result<Unit> {
        val ref = db.collection("reports").document(report.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                ref,
                mapOf(
                    "status" to newStatus,
                    "adminNote" to InputSanitizer.sanitizePlainText(adminNote).take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("moderation_logs").document(),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to "report_$newStatus",
                    "targetType" to "report",
                    "targetId" to report.id,
                    "targetName" to report.targetTitle.take(120),
                    "reason" to adminNote.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        adminUid: String,
        adminEmail: String,
        slug: String,
        nameEn: String,
        nameHi: String,
        sortOrder: Int,
        active: Boolean
    ): Result<Unit> {
        val cleanSlug = InputSanitizer.toSafeDocumentId(slug)
        val ref = db.collection("categories").document(cleanSlug)
        return try {
            requireUserId()
            val existing = ref.get().await()
            val payload = if (existing.exists()) {
                mapOf(
                    "nameEn" to nameEn.trim().take(50),
                    "nameHi" to nameHi.trim().take(60),
                    "sortOrder" to sortOrder.toLong(),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "slug" to slug.trim().take(40),
                    "nameEn" to nameEn.trim().take(50),
                    "nameHi" to nameHi.trim().take(60),
                    "iconName" to "category",
                    "sortOrder" to sortOrder.toLong(),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            if (existing.exists()) ref.update(payload).await() else ref.set(payload).await()
            db.collection("moderation_logs").add(
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to "save_category",
                    "targetType" to "category",
                    "targetId" to cleanSlug,
                    "targetName" to nameEn.take(120),
                    "reason" to "active=$active",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun hideReportedReview(
        adminUid: String,
        adminEmail: String,
        appId: String,
        reviewUserId: String
    ): Result<Unit> {
        val reviewRef = db.collection("apps").document(appId).collection("reviews").document(reviewUserId)
        return try {
            requireUserId()
            reviewRef.update(
                mapOf(
                    "hidden" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("moderation_logs").add(
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail.take(160),
                    "action" to "hide_review",
                    "targetType" to "review",
                    "targetId" to "${appId}_$reviewUserId".take(128),
                    "targetName" to "Review by $reviewUserId".take(120),
                    "reason" to "Hidden by admin moderation",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reviewRef.path)
            Result.failure(e)
        }
    }
}
