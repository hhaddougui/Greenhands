package com.example.data

import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VolunteerRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with your organization Google account first.")
    }

    fun observeOrganization(expectedUid: String): Flow<OrganizationProfile?> = flow {
        require(expectedUid.isNotBlank()) { "Organization UID must not be blank" }
        val docRef = db.collection(ORGANIZATIONS_COLLECTION).document(expectedUid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            OrganizationProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeVolunteers(expectedUid: String): Flow<List<VolunteerSubmission>> = flow {
        require(expectedUid.isNotBlank()) { "Organization UID must not be blank" }
        val colRef = db.collection(ORGANIZATIONS_COLLECTION)
            .document(expectedUid)
            .collection(VOLUNTEERS_SUBCOLLECTION)
        emitAll(
            colRef.orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VolunteerSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrganization(
        orgName: String,
        coordinatorWhatsApp: String,
        whatsappGroupName: String
    ): Result<OrganizationProfile> {
        var docPath = ORGANIZATIONS_COLLECTION
        return try {
            val uid = requireUserId()
            val cleanOrg = orgName.trim().take(80)
            require(cleanOrg.isNotEmpty()) { "Organization name cannot be empty." }
            val cleanWa = coordinatorWhatsApp.trim().take(30)
            val cleanGroup = whatsappGroupName.trim().take(80)

            val docRef = db.collection(ORGANIZATIONS_COLLECTION).document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val updates = mapOf<String, Any>(
                    "orgName" to cleanOrg,
                    "coordinatorWhatsApp" to cleanWa,
                    "whatsappGroupName" to cleanGroup,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf<String, Any>(
                    "ownerUid" to uid,
                    "orgName" to cleanOrg,
                    "coordinatorWhatsApp" to cleanWa,
                    "whatsappGroupName" to cleanGroup,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }

            Result.success(
                OrganizationProfile(
                    id = uid,
                    ownerUid = uid,
                    orgName = cleanOrg,
                    coordinatorWhatsApp = cleanWa,
                    whatsappGroupName = cleanGroup
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitVolunteer(
        firstName: String,
        phoneNumber: String,
        availabilityDays: List<String>,
        availabilityTimes: List<String>,
        skills: List<String>,
        notes: String
    ): Result<VolunteerSubmission> {
        var docPath = "$ORGANIZATIONS_COLLECTION/${auth.currentUser?.uid ?: "unauthenticated"}/$VOLUNTEERS_SUBCOLLECTION"
        return try {
            val uid = requireUserId()
            val cleanFirstName = firstName.trim().take(60)
            val cleanPhone = phoneNumber.trim().take(30)
            val cleanDays = availabilityDays.distinct().take(7)
            val cleanTimes = availabilityTimes.distinct().take(3)
            val cleanSkills = skills.distinct().take(12)
            val cleanNotes = notes.trim().take(500)

            require(cleanFirstName.isNotEmpty()) { "First name is required." }
            require(cleanPhone.count { it.isDigit() } >= 7) { "Enter a valid phone number." }
            require(cleanDays.isNotEmpty() || cleanTimes.isNotEmpty()) {
                "Select at least one day or time slot."
            }

            val docRef = db.collection(ORGANIZATIONS_COLLECTION)
                .document(uid)
                .collection(VOLUNTEERS_SUBCOLLECTION)
                .document()
            docPath = docRef.path

            val payload = buildMap<String, Any?> {
                put("ownerUid", uid)
                put("firstName", cleanFirstName)
                put("phoneNumber", cleanPhone)
                put("availabilityDays", cleanDays)
                put("availabilityTimes", cleanTimes)
                put("skills", cleanSkills)
                if (cleanNotes.isNotEmpty()) {
                    put("notes", cleanNotes)
                }
                put("status", VolunteerStatus.PENDING.name)
                put("whatsappShared", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.filterValues { it != null }

            docRef.set(payload).await()

            Result.success(
                VolunteerSubmission(
                    id = docRef.id,
                    ownerUid = uid,
                    firstName = cleanFirstName,
                    phoneNumber = cleanPhone,
                    availabilityDays = cleanDays,
                    availabilityTimes = cleanTimes,
                    skills = cleanSkills,
                    notes = cleanNotes,
                    status = VolunteerStatus.PENDING.name,
                    whatsappShared = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markWhatsappShared(volunteerId: String): Result<Unit> {
        var docPath = "$ORGANIZATIONS_COLLECTION/${auth.currentUser?.uid ?: "unauthenticated"}/$VOLUNTEERS_SUBCOLLECTION/$volunteerId"
        return try {
            val uid = requireUserId()
            require(volunteerId.isNotBlank()) { "Volunteer ID must not be blank." }
            val docRef = db.collection(ORGANIZATIONS_COLLECTION)
                .document(uid)
                .collection(VOLUNTEERS_SUBCOLLECTION)
                .document(volunteerId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "whatsappShared" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateVolunteerStatus(volunteerId: String, status: VolunteerStatus): Result<Unit> {
        var docPath = "$ORGANIZATIONS_COLLECTION/${auth.currentUser?.uid ?: "unauthenticated"}/$VOLUNTEERS_SUBCOLLECTION/$volunteerId"
        return try {
            val uid = requireUserId()
            require(volunteerId.isNotBlank()) { "Volunteer ID must not be blank." }
            val docRef = db.collection(ORGANIZATIONS_COLLECTION)
                .document(uid)
                .collection(VOLUNTEERS_SUBCOLLECTION)
                .document(volunteerId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVolunteer(volunteerId: String): Result<Unit> {
        var docPath = "$ORGANIZATIONS_COLLECTION/${auth.currentUser?.uid ?: "unauthenticated"}/$VOLUNTEERS_SUBCOLLECTION/$volunteerId"
        return try {
            val uid = requireUserId()
            require(volunteerId.isNotBlank()) { "Volunteer ID must not be blank." }
            val docRef = db.collection(ORGANIZATIONS_COLLECTION)
                .document(uid)
                .collection(VOLUNTEERS_SUBCOLLECTION)
                .document(volunteerId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val ORGANIZATIONS_COLLECTION = "organizations"
        const val VOLUNTEERS_SUBCOLLECTION = "volunteers"
    }
}
