package com.example

import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.util.PersonIntegrityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonIntegrityHelperTest {

    private fun person(
        id: Long,
        name: String,
        folderId: Long = 0L,
        isArchived: Boolean = false,
        isDeleted: Boolean = false,
        createdAt: Long = 1000L
    ) = PersonEntity(
        id = id,
        name = name,
        folderId = folderId,
        isArchived = isArchived,
        isDeleted = isDeleted,
        createdAt = createdAt
    )

    private fun folder(
        id: Long,
        name: String,
        parentFolderId: Long? = null,
        personId: Long = 0L,
        isArchived: Boolean = false,
        isDeleted: Boolean = false
    ) = FolderEntity(
        id = id,
        name = name,
        parentFolderId = parentFolderId,
        personId = personId,
        isArchived = isArchived,
        isDeleted = isDeleted
    )

    private fun debt(
        id: Long,
        personId: Long,
        amount: Double = 10.0,
        date: Long = 5000L,
        isDeleted: Boolean = false,
        deletedTimestamp: Long = 0L
    ) = DebtPaybackEntity(
        id = id,
        personId = personId,
        amount = amount,
        isDebt = 1,
        date = date,
        isDeleted = isDeleted,
        deletedTimestamp = deletedTimestamp
    )

    @Test
    fun cleanDatabaseProducesZeroChanges() {
        val folders = listOf(
            folder(id = 1, name = "Work"),
            folder(id = 2, name = "Clients", parentFolderId = 1)
        )
        val persons = listOf(
            person(id = 1, name = "Alice", folderId = 0),
            person(id = 2, name = "Bob", folderId = 1),
            person(id = 3, name = "Charlie", folderId = 2),
            person(id = 4, name = "Diana", isArchived = true)
        )
        val debts = listOf(
            debt(id = 1, personId = 1),
            debt(id = 2, personId = 2),
            debt(id = 3, personId = 3),
            debt(id = 4, personId = 4)
        )

        val plan = PersonIntegrityHelper.planRepair(persons, folders, debts)

        assertFalse(plan.hasChanges)
        assertTrue(plan.recoveredGroups.isEmpty())
        assertTrue(plan.updatedPersons.isEmpty())
        assertTrue(plan.warnings.isEmpty())
    }

    @Test
    fun orphanedDebtsCreateRecoveredContactsWithoutDroppingDebts() {
        val persons = listOf(
            person(id = 1, name = "Recovered Contact #99") // collides with default base name
        )
        val debts = listOf(
            debt(id = 10, personId = 99, date = 2000L, isDeleted = false),
            debt(id = 11, personId = 99, date = 3000L, isDeleted = true, deletedTimestamp = 4000L),
            debt(id = 12, personId = 42, date = 1500L, isDeleted = true, deletedTimestamp = 7000L),
            debt(id = 13, personId = 42, date = 1600L, isDeleted = true, deletedTimestamp = 8000L)
        )

        val plan = PersonIntegrityHelper.planRepair(persons, emptyList(), debts)

        assertEquals(2, plan.recoveredGroups.size)

        val group42 = plan.recoveredGroups.first { it.missingPersonId == 42L }
        assertEquals("Recovered Contact #42", group42.personTemplate.name)
        assertTrue(group42.personTemplate.isDeleted) // deleted-only group stays in Recycle Bin
        assertEquals(8000L, group42.personTemplate.deletedTimestamp)
        assertEquals(1500L, group42.personTemplate.createdAt)
        assertEquals(listOf(12L, 13L), group42.debtIds)

        val group99 = plan.recoveredGroups.first { it.missingPersonId == 99L }
        assertEquals("Recovered Contact #99 (2)", group99.personTemplate.name)
        assertFalse(group99.personTemplate.isDeleted) // has active debt -> visible in People
        assertEquals(0L, group99.personTemplate.folderId)
        assertEquals(2000L, group99.personTemplate.createdAt)
        assertEquals(listOf(10L, 11L), group99.debtIds)

        assertTrue(plan.warnings.any { it.contains("2 recovered contact(s)") && it.contains("4 debt(s)") })
    }

    @Test
    fun activeContactsInMissingDeletedArchivedPerContactOrUnreachableFoldersAreRescued() {
        val folders = listOf(
            folder(id = 1, name = "ValidRoot"),
            folder(id = 2, name = "ValidSub", parentFolderId = 1),
            folder(id = 3, name = "Deleted", isDeleted = true),
            folder(id = 4, name = "Archived", isArchived = true),
            folder(id = 5, name = "PerContact", personId = 100),
            folder(id = 6, name = "ChildOfArchived", parentFolderId = 4),
            folder(id = 7, name = "CycleA", parentFolderId = 8),
            folder(id = 8, name = "CycleB", parentFolderId = 7)
        )
        val persons = listOf(
            person(id = 1, name = "SafeRoot", folderId = 0),
            person(id = 2, name = "SafeSub", folderId = 2),
            person(id = 3, name = "InMissing", folderId = 999),
            person(id = 4, name = "InDeleted", folderId = 3),
            person(id = 5, name = "InArchived", folderId = 4),
            person(id = 6, name = "InPerContact", folderId = 5),
            person(id = 7, name = "InUnreachableSub", folderId = 6),
            person(id = 8, name = "InCycle", folderId = 7),
            person(id = 9, name = "ArchivedPersonInArchivedFolder", folderId = 4, isArchived = true)
        )

        val plan = PersonIntegrityHelper.planRepair(persons, folders, emptyList())
        val updatedIds = plan.updatedPersons.map { it.id }.toSet()

        assertEquals(setOf(3L, 4L, 5L, 6L, 7L, 8L), updatedIds)
        assertTrue(plan.updatedPersons.all { it.folderId == 0L })
        assertTrue(plan.warnings.any { it.contains("Moved 6 contact(s)") })
    }

    @Test
    fun duplicateNamesAcrossFoldersAndArchiveAreRenamedWithoutMerging() {
        val folders = listOf(
            folder(id = 1, name = "FolderA"),
            folder(id = 2, name = "SubFolder", parentFolderId = 1)
        )
        val persons = listOf(
            // Archived contact with earlier createdAt must still lose to active contact
            person(id = 1, name = "Alice", isArchived = true, createdAt = 100L),
            person(id = 2, name = "  alice  ", folderId = 2, createdAt = 500L),
            person(id = 3, name = "ALICE", folderId = 1, createdAt = 500L),
            person(id = 4, name = "Alice", folderId = 0, createdAt = 600L),
            // Deleted contact with same name should NOT collide or be modified
            person(id = 5, name = "Alice", isDeleted = true, createdAt = 50L)
        )

        val plan = PersonIntegrityHelper.planRepair(persons, folders, emptyList())
        val byId = plan.updatedPersons.associateBy { it.id }

        // id=2 (active, createdAt=500, lower id than 3) keeps trimmed "alice"
        assertEquals("alice", byId[2]?.name)
        // id=3 (active, createdAt=500, higher id) becomes "ALICE (2)"
        assertEquals("ALICE (2)", byId[3]?.name)
        // id=4 (active, createdAt=600) becomes "Alice (3)"
        assertEquals("Alice (3)", byId[4]?.name)
        // id=1 (archived, even though createdAt=100) becomes "Alice (4)"
        assertEquals("Alice (4)", byId[1]?.name)
        // Deleted contact untouched
        assertFalse(byId.containsKey(5L))
    }

    @Test
    fun blankContactNameGetsFallbackAndIsMadeUnique() {
        val persons = listOf(
            person(id = 7, name = "   "),
            person(id = 8, name = "Recovered Contact #7")
        )

        val plan = PersonIntegrityHelper.planRepair(persons, emptyList(), emptyList())
        val byId = plan.updatedPersons.associateBy { it.id }

        assertEquals("Recovered Contact #7", byId[7]?.name)
        assertEquals("Recovered Contact #7 (2)", byId[8]?.name)
    }

    @Test
    fun isNameTakenAndMakeUniqueCopyNameRespectGlobalScopeAndWhitespace() {
        val existing = listOf(
            person(id = 1, name = "John   Doe", folderId = 5),
            person(id = 2, name = "Jane Smith", isArchived = true),
            person(id = 3, name = "Deleted Guy", isDeleted = true),
            person(id = 4, name = "John Doe (Copy)", folderId = 2)
        )

        assertTrue(PersonIntegrityHelper.isNameTaken("john doe", existing))
        assertTrue(PersonIntegrityHelper.isNameTaken("JANE   SMITH", existing))
        assertFalse(PersonIntegrityHelper.isNameTaken("john doe", existing, excludePersonId = 1))
        assertFalse(PersonIntegrityHelper.isNameTaken("Deleted Guy", existing))

        val taken = existing.filter { !it.isDeleted }.map { PersonIntegrityHelper.normalizeName(it.name) }.toSet()
        assertEquals("John Doe (Copy 2)", PersonIntegrityHelper.makeUniqueCopyName("John Doe", taken))
        assertEquals("Jane Smith (Copy)", PersonIntegrityHelper.makeUniqueCopyName("Jane Smith", taken))
    }
}
