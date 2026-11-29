package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActivityLogRecord
import com.example.data.model.ActivityOutcome
import com.example.data.model.BugReportRecord
import com.example.data.model.SavedApiRequest
import com.example.data.model.SavedAutomationScript
import com.example.data.model.TestCaseRecord
import com.example.data.model.TestManagementProject
import com.example.data.model.UserProgressProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QaLabRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleStreamError(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProgressProfile> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    UserProgressProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProgressProfile(userId = userId)
            }
            .handleStreamError(userId, OperationType.GET, "users/$userId")

    suspend fun ensureProfileInitialized(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "testsExecuted" to 0L,
                    "bugsReported" to 0L,
                    "scriptsCompleted" to 0L,
                    "darkThemeEnabled" to true,
                    "completedLessonIds" to emptyList<String>(),
                    "completedChallengeIds" to emptyList<String>(),
                    "unlockedAchievements" to emptyList<String>(),
                    "completedProjectIds" to emptyList<String>(),
                    "lastModuleRoute" to "dashboard",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setThemePreference(darkEnabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            ensureProfileInitialized()
            db.collection("users").document(uid).update(
                mapOf(
                    "darkThemeEnabled" to darkEnabled,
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

    suspend fun updateLastModuleRoute(route: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val safeRoute = route.take(64)
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "lastModuleRoute" to safeRoute,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardProgress(
        xpDelta: Long,
        testsDelta: Long = 0L,
        bugsDelta: Long = 0L,
        scriptsDelta: Long = 0L,
        completedLessonId: String? = null,
        completedChallengeId: String? = null,
        completedProjectId: String? = null,
        unlockedAchievement: String? = null,
        activityTitle: String,
        activityModule: String,
        outcome: ActivityOutcome = ActivityOutcome.PASS
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            ensureProfileInitialized()
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val current = snap.toObject(UserProgressProfile::class.java) ?: UserProgressProfile(userId = uid)

            val nextLessons = if (completedLessonId != null && completedLessonId !in current.completedLessonIds) {
                (current.completedLessonIds + completedLessonId).take(100)
            } else current.completedLessonIds

            val nextChallenges = if (completedChallengeId != null && completedChallengeId !in current.completedChallengeIds) {
                (current.completedChallengeIds + completedChallengeId).take(100)
            } else current.completedChallengeIds

            val nextProjects = if (completedProjectId != null && completedProjectId !in current.completedProjectIds) {
                (current.completedProjectIds + completedProjectId).take(20)
            } else current.completedProjectIds

            val autoAchievements = buildList {
                if (unlockedAchievement != null) add(unlockedAchievement)
                if (current.testsExecuted + testsDelta >= 1) add("first_test_run")
                if (current.bugsReported + bugsDelta >= 1) add("bug_hunter")
                if (current.scriptsCompleted + scriptsDelta >= 1) add("automation_rookie")
                if (current.xp + xpDelta >= 400) add("level_3_api_tester")
                if (nextProjects.isNotEmpty()) add("capstone_finisher")
            }
            val nextAchievements = (current.unlockedAchievements + autoAchievements).distinct().take(50)

            val updates = mapOf(
                "xp" to (current.xp + xpDelta).coerceIn(0L, 1000000L),
                "testsExecuted" to (current.testsExecuted + testsDelta).coerceIn(0L, 1000000L),
                "bugsReported" to (current.bugsReported + bugsDelta).coerceIn(0L, 100000L),
                "scriptsCompleted" to (current.scriptsCompleted + scriptsDelta).coerceIn(0L, 100000L),
                "completedLessonIds" to nextLessons,
                "completedChallengeIds" to nextChallenges,
                "completedProjectIds" to nextProjects,
                "unlockedAchievements" to nextAchievements,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()

            val actRef = docRef.collection("activities").document()
            actRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to activityTitle.take(160).ifBlank { "QA Lab Activity" },
                    "module" to activityModule.take(60).ifBlank { "QA Lab" },
                    "xpEarned" to xpDelta.coerceIn(0L, 5000L),
                    "outcome" to outcome.name,
                    "createdAt" to FieldValue.serverTimestamp()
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

    fun observeActivities(userId: String): Flow<List<ActivityLogRecord>> =
        db.collection("users").document(userId).collection("activities")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map { it.toObjects(ActivityLogRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/activities")

    // --- Manual Test Cases ---
    fun observeTestCases(userId: String): Flow<List<TestCaseRecord>> =
        db.collection("users").document(userId).collection("testCases")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(TestCaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/testCases")

    suspend fun saveTestCase(record: TestCaseRecord): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/testCases"
        return try {
            val uid = requireUserId()
            require(record.title.trim().isNotEmpty()) { "Test case title is required" }
            require(record.steps.trim().isNotEmpty()) { "Test steps are required" }
            require(record.expectedResult.trim().isNotEmpty()) { "Expected result is required" }

            val col = db.collection("users").document(uid).collection("testCases")
            if (record.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to record.title.trim().take(160),
                        "scenario" to record.scenario.trim().take(500),
                        "steps" to record.steps.trim().take(2000),
                        "testData" to record.testData.trim().take(1000),
                        "expectedResult" to record.expectedResult.trim().take(1000),
                        "status" to record.status,
                        "comment" to record.comment.trim().take(1000),
                        "moduleTag" to record.moduleTag.trim().ifBlank { "Manual Testing" }.take(60),
                        "projectId" to record.projectId.trim().take(80),
                        "linkedBugId" to record.linkedBugId.trim().take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(record.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to record.title.trim().take(160),
                        "scenario" to record.scenario.trim().take(500),
                        "steps" to record.steps.trim().take(2000),
                        "testData" to record.testData.trim().take(1000),
                        "expectedResult" to record.expectedResult.trim().take(1000),
                        "status" to record.status,
                        "comment" to record.comment.trim().take(1000),
                        "moduleTag" to record.moduleTag.trim().ifBlank { "Manual Testing" }.take(60),
                        "projectId" to record.projectId.trim().take(80),
                        "linkedBugId" to record.linkedBugId.trim().take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(record.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTestCase(id: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/testCases/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("testCases").document(id)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Bug Reports ---
    fun observeBugReports(userId: String): Flow<List<BugReportRecord>> =
        db.collection("users").document(userId).collection("bugReports")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(BugReportRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/bugReports")

    suspend fun saveBugReport(record: BugReportRecord): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/bugReports"
        return try {
            val uid = requireUserId()
            require(record.title.trim().length >= 3) { "Bug title must be at least 3 characters" }
            require(record.description.trim().isNotEmpty()) { "Description is required" }
            require(record.stepsToReproduce.trim().isNotEmpty()) { "Steps to reproduce are required" }
            require(record.expectedResult.trim().isNotEmpty()) { "Expected result is required" }
            require(record.actualResult.trim().isNotEmpty()) { "Actual result is required" }
            require(record.environment.trim().isNotEmpty()) { "Environment is required" }

            val col = db.collection("users").document(uid).collection("bugReports")
            if (record.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to record.title.trim().take(160),
                        "description" to record.description.trim().take(2000),
                        "stepsToReproduce" to record.stepsToReproduce.trim().take(2000),
                        "expectedResult" to record.expectedResult.trim().take(1000),
                        "actualResult" to record.actualResult.trim().take(1000),
                        "environment" to record.environment.trim().take(200),
                        "severity" to record.severity,
                        "priority" to record.priority,
                        "status" to record.status,
                        "linkedTestCaseId" to record.linkedTestCaseId.trim().take(128),
                        "attachmentNote" to record.attachmentNote.trim().take(300),
                        "qualityScore" to record.qualityScore.coerceIn(0L, 100L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(record.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to record.title.trim().take(160),
                        "description" to record.description.trim().take(2000),
                        "stepsToReproduce" to record.stepsToReproduce.trim().take(2000),
                        "expectedResult" to record.expectedResult.trim().take(1000),
                        "actualResult" to record.actualResult.trim().take(1000),
                        "environment" to record.environment.trim().take(200),
                        "severity" to record.severity,
                        "priority" to record.priority,
                        "status" to record.status,
                        "linkedTestCaseId" to record.linkedTestCaseId.trim().take(128),
                        "attachmentNote" to record.attachmentNote.trim().take(300),
                        "qualityScore" to record.qualityScore.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(record.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBugReport(id: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/bugReports/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("bugReports").document(id)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Saved API Requests ---
    fun observeApiRequests(userId: String): Flow<List<SavedApiRequest>> =
        db.collection("users").document(userId).collection("apiRequests")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(SavedApiRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/apiRequests")

    suspend fun saveApiRequest(req: SavedApiRequest): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/apiRequests"
        return try {
            val uid = requireUserId()
            require(req.name.trim().isNotEmpty()) { "Request name is required" }
            require(req.url.trim().isNotEmpty()) { "URL is required" }
            val col = db.collection("users").document(uid).collection("apiRequests")
            if (req.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to req.name.trim().take(120),
                        "folderName" to req.folderName.trim().ifBlank { "Default Collection" }.take(80),
                        "method" to req.method,
                        "url" to req.url.trim().take(500),
                        "headersText" to req.headersText.take(2000),
                        "queryParamsText" to req.queryParamsText.take(1000),
                        "authType" to req.authType,
                        "authValue" to req.authValue.take(500),
                        "bodyText" to req.bodyText.take(8000),
                        "testScript" to req.testScript.take(4000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(req.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to req.name.trim().take(120),
                        "folderName" to req.folderName.trim().ifBlank { "Default Collection" }.take(80),
                        "method" to req.method,
                        "url" to req.url.trim().take(500),
                        "headersText" to req.headersText.take(2000),
                        "queryParamsText" to req.queryParamsText.take(1000),
                        "authType" to req.authType,
                        "authValue" to req.authValue.take(500),
                        "bodyText" to req.bodyText.take(8000),
                        "testScript" to req.testScript.take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(req.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteApiRequest(id: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/apiRequests/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("apiRequests").document(id)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Automation Scripts ---
    fun observeAutomationScripts(userId: String): Flow<List<SavedAutomationScript>> =
        db.collection("users").document(userId).collection("automationScripts")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(SavedAutomationScript::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/automationScripts")

    suspend fun saveAutomationScript(script: SavedAutomationScript): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/automationScripts"
        return try {
            val uid = requireUserId()
            require(script.title.trim().isNotEmpty()) { "Script title is required" }
            require(script.code.trim().isNotEmpty()) { "Script code is required" }
            val col = db.collection("users").document(uid).collection("automationScripts")
            if (script.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to script.title.trim().take(120),
                        "framework" to script.framework,
                        "code" to script.code.take(10000),
                        "lastStatus" to script.lastStatus,
                        "lastOutput" to script.lastOutput.take(4000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(script.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to script.title.trim().take(120),
                        "framework" to script.framework,
                        "code" to script.code.take(10000),
                        "lastStatus" to script.lastStatus,
                        "lastOutput" to script.lastOutput.take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(script.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Test Management Projects ---
    fun observeTestProjects(userId: String): Flow<List<TestManagementProject>> =
        db.collection("users").document(userId).collection("testProjects")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(TestManagementProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .handleStreamError(userId, OperationType.LIST, "users/$userId/testProjects")

    suspend fun saveTestProject(project: TestManagementProject): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/testProjects"
        return try {
            val uid = requireUserId()
            require(project.name.trim().isNotEmpty()) { "Project name is required" }
            require(project.domain.trim().isNotEmpty()) { "Domain is required" }
            val col = db.collection("users").document(uid).collection("testProjects")
            if (project.id.isBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to project.name.trim().take(120),
                        "domain" to project.domain.trim().take(80),
                        "description" to project.description.trim().take(1000),
                        "planSummary" to project.planSummary.trim().take(1500),
                        "suiteCount" to project.suiteCount.coerceIn(0L, 1000L),
                        "totalCases" to project.totalCases.coerceIn(0L, 10000L),
                        "passedCases" to project.passedCases.coerceIn(0L, 10000L),
                        "failedCases" to project.failedCases.coerceIn(0L, 10000L),
                        "blockedCases" to project.blockedCases.coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(project.id)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to project.name.trim().take(120),
                        "domain" to project.domain.trim().take(80),
                        "description" to project.description.trim().take(1000),
                        "planSummary" to project.planSummary.trim().take(1500),
                        "suiteCount" to project.suiteCount.coerceIn(0L, 1000L),
                        "totalCases" to project.totalCases.coerceIn(0L, 10000L),
                        "passedCases" to project.passedCases.coerceIn(0L, 10000L),
                        "failedCases" to project.failedCases.coerceIn(0L, 10000L),
                        "blockedCases" to project.blockedCases.coerceIn(0L, 10000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(project.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
