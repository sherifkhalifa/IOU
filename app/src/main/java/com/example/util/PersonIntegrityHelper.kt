package com.example.util

import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import java.util.Locale
import kotlin.math.abs

data class RecoveredPersonGroup(
    val missingPersonId: Long,
    val personTemplate: PersonEntity,
    val debtIds: List<Long>
)

data class IntegrityRepairPlan(
    val recoveredGroups: List<RecoveredPersonGroup>,
    val updatedPersons: List<PersonEntity>,
    val warnings: List<String>
) {
    val hasChanges: Boolean
        get() = recoveredGroups.isNotEmpty() || updatedPersons.isNotEmpty()
}

object PersonIntegrityHelper {
    private val MULTI_SPACE_REGEX = Regex("\\s+")

    fun cleanDisplayName(name: String): String {
        return name.trim().replace(MULTI_SPACE_REGEX, " ")
    }

    fun normalizeName(name: String): String {
        return cleanDisplayName(name).lowercase(Locale.ROOT)
    }

    fun makeUniqueName(baseName: String, takenNormalized: Set<String>): String {
        val cleaned = cleanDisplayName(baseName).ifEmpty { "Recovered Contact" }
        val baseNorm = cleaned.lowercase(Locale.ROOT)
        if (baseNorm !in takenNormalized) return cleaned

        var counter = 2
        while (true) {
            val candidate = "$cleaned ($counter)"
            if (candidate.lowercase(Locale.ROOT) !in takenNormalized) {
                return candidate
            }
            counter++
        }
    }

    fun makeUniqueCopyName(baseName: String, takenNormalized: Set<String>): String {
        val cleaned = cleanDisplayName(baseName).ifEmpty { "Contact" }
        var candidate = "$cleaned (Copy)"
        var counter = 2
        while (candidate.lowercase(Locale.ROOT) in takenNormalized) {
            candidate = "$cleaned (Copy $counter)"
            counter++
        }
        return candidate
    }

    /**
     * Checks uniqueness across ALL non-deleted contacts (active AND archived, across root and
     * every folder/subfolder), case-insensitively and ignoring extra whitespace.
     */
    fun isNameTaken(
        name: String,
        existingPersons: List<PersonEntity>,
        excludePersonId: Long? = null
    ): Boolean {
        val targetNorm = normalizeName(name)
        if (targetNorm.isEmpty()) return false
        return existingPersons.any { p ->
            !p.isDeleted &&
                (excludePersonId == null || p.id != excludePersonId) &&
                normalizeName(p.name) == targetNorm
        }
    }

    /**
     * Produces a minimal, non-destructive repair plan:
     * 1. Never deletes any debt or contact, and never merges two contacts together.
     * 2. Groups debts whose `personId` is missing from [persons] and plans a visible recovered
     *    contact for each missing group (keeping deleted-only groups safely in Recycle Bin).
     * 3. Moves any active contact stuck inside a missing, deleted, archived, or per-contact folder
     *    back to root (`folderId = 0L`) so it is always visible in the People tab.
     * 4. Ensures every non-deleted contact name is globally unique (across all folders, subfolders,
     *    and archived items) by appending ` (2)`, ` (3)`, ... only to duplicates. Active contacts
     *    and earlier-created/lower-ID contacts keep their original name.
     */
    fun planRepair(
        persons: List<PersonEntity>,
        folders: List<FolderEntity>,
        debts: List<DebtPaybackEntity>
    ): IntegrityRepairPlan {
        val folderById = folders.associateBy { it.id }
        val existingPersonIds = persons.map { it.id }.toSet()

        // Track edits by person id so a person needing both folder rescue and rename is updated once
        val modifiedById = LinkedHashMap<Long, PersonEntity>()
        val takenNormalized = HashSet<String>()

        var rescuedFolderCount = 0
        var renamedDuplicateCount = 0

        // Order non-deleted persons: active before archived, then earliest createdAt, then lowest id
        val nonDeletedOrdered = persons
            .filter { !it.isDeleted }
            .sortedWith(
                compareBy<PersonEntity> { if (it.isArchived) 1 else 0 }
                    .thenBy { if (it.createdAt > 0L) it.createdAt else Long.MAX_VALUE }
                    .thenBy { it.id }
            )

        fun isFolderReachableFromRoot(folderId: Long): Boolean {
            val visited = HashSet<Long>()
            var currentId: Long? = folderId
            while (currentId != null && currentId > 0L) {
                if (!visited.add(currentId)) return false // cycle detected
                val folder = folderById[currentId] ?: return false
                if (folder.isDeleted || folder.isArchived || folder.personId != 0L) {
                    return false
                }
                currentId = folder.parentFolderId
            }
            return true
        }

        for (p in nonDeletedOrdered) {
            var updated = p

            // 1. Rescue active contact from missing, deleted, archived, per-contact, or unreachable/cyclic folder
            if (!p.isArchived && p.folderId > 0L) {
                if (!isFolderReachableFromRoot(p.folderId)) {
                    updated = updated.copy(folderId = 0L)
                    rescuedFolderCount++
                }
            }

            // 2. Enforce globally unique, trimmed, non-blank contact name
            val rawClean = cleanDisplayName(updated.name)
            val fallbackBase = rawClean.ifEmpty { "Recovered Contact #${p.id}" }
            val uniqueName = makeUniqueName(fallbackBase, takenNormalized)
            if (uniqueName != updated.name) {
                // Only count as duplicate rename when name actually changed beyond trivial casing/whitespace
                if (rawClean.isEmpty() || normalizeName(rawClean) in takenNormalized) {
                    renamedDuplicateCount++
                }
                updated = updated.copy(name = uniqueName)
            }
            takenNormalized.add(normalizeName(uniqueName))

            if (updated != p) {
                modifiedById[p.id] = updated
            }
        }

        // 3. Create recovered contacts for any debts whose personId does not exist in `persons`
        val orphanedByPersonId = debts
            .filter { it.personId !in existingPersonIds }
            .groupBy { it.personId }
            .toSortedMap()

        val recoveredGroups = mutableListOf<RecoveredPersonGroup>()
        for ((missingId, orphanDebts) in orphanedByPersonId) {
            val hasActiveDebt = orphanDebts.any { !it.isDeleted }
            val baseName = if (missingId > 0L) "Recovered Contact #$missingId" else "Recovered Contact"
            val uniqueName = makeUniqueName(baseName, takenNormalized)
            takenNormalized.add(normalizeName(uniqueName))

            val createdAt = orphanDebts
                .map { it.date }
                .filter { it > 0L }
                .minOrNull() ?: System.currentTimeMillis()
            val deletedTs = if (!hasActiveDebt) {
                orphanDebts.maxOfOrNull { it.deletedTimestamp } ?: System.currentTimeMillis()
            } else 0L

            val template = PersonEntity(
                id = 0L,
                name = uniqueName,
                profileImgColorIndex = abs(uniqueName.hashCode()) % 12,
                folderId = 0L,
                isArchived = false,
                isDeleted = !hasActiveDebt,
                deletedTimestamp = deletedTs,
                createdAt = createdAt
            )
            recoveredGroups.add(
                RecoveredPersonGroup(
                    missingPersonId = missingId,
                    personTemplate = template,
                    debtIds = orphanDebts.map { it.id }
                )
            )
        }

        val warnings = mutableListOf<String>()
        if (recoveredGroups.isNotEmpty()) {
            val totalOrphanDebts = recoveredGroups.sumOf { it.debtIds.size }
            warnings.add("Created ${recoveredGroups.size} recovered contact(s) for $totalOrphanDebts debt(s) that had no contact.")
        }
        if (rescuedFolderCount > 0) {
            warnings.add("Moved $rescuedFolderCount contact(s) out of missing or hidden folder(s) into People.")
        }
        if (renamedDuplicateCount > 0) {
            warnings.add("Renamed $renamedDuplicateCount duplicate contact name(s) to keep names globally unique.")
        }

        return IntegrityRepairPlan(
            recoveredGroups = recoveredGroups,
            updatedPersons = modifiedById.values.toList(),
            warnings = warnings
        )
    }
}
