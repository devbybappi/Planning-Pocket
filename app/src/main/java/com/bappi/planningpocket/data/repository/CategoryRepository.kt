package com.bappi.planningpocket.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.bappi.planningpocket.data.local.DefaultCategories
import com.bappi.planningpocket.data.local.dao.CategoryDao
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class CategoryError {
    NAME_BLANK,
    NAME_TOO_LONG,
    NAME_DUPLICATE,
    NOT_FOUND,

    /** Built-in categories can't be renamed or deleted. */
    DEFAULT_PROTECTED,

    /** Transactions or category budgets still use this category. */
    IN_USE,
}

class CategoryRepository(
    private val dao: CategoryDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {

    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> =
        dao.observeByType(type.name)

    fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    /** Call at every app start. Safe to repeat: existing rows are left untouched. */
    suspend fun ensureDefaults() {
        dao.insertAllIgnoringExisting(DefaultCategories.build(now()))
    }

    suspend fun addCustom(
        name: String,
        type: TransactionType,
        iconKey: String = DEFAULT_CUSTOM_ICON,
    ): Outcome<String, CategoryError> {
        val cleanName = name.trim()
        validateName(cleanName)?.let { return Outcome.Failure(it) }
        if (dao.countWithName(type.name, cleanName, excludeId = "") > 0) {
            return Outcome.Failure(CategoryError.NAME_DUPLICATE)
        }

        val timestamp = now()
        val category = CategoryEntity(
            id = newId(),
            name = cleanName,
            type = type,
            iconKey = iconKey,
            isDefault = false,
            sortOrder = (dao.maxSortOrder(type.name) ?: -1) + 1,
            createdAt = timestamp,
            updatedAt = timestamp,
        )
        dao.insert(category)
        return Outcome.Success(category.id)
    }

    suspend fun rename(id: String, newName: String): Outcome<Unit, CategoryError> {
        val existing = dao.getById(id) ?: return Outcome.Failure(CategoryError.NOT_FOUND)
        if (existing.isDefault) return Outcome.Failure(CategoryError.DEFAULT_PROTECTED)

        val cleanName = newName.trim()
        validateName(cleanName)?.let { return Outcome.Failure(it) }
        if (dao.countWithName(existing.type.name, cleanName, excludeId = id) > 0) {
            return Outcome.Failure(CategoryError.NAME_DUPLICATE)
        }

        return if (dao.update(existing.copy(name = cleanName, updatedAt = now())) == 0) {
            Outcome.Failure(CategoryError.NOT_FOUND)
        } else Outcome.Success(Unit)
    }

    suspend fun delete(id: String): Outcome<Unit, CategoryError> {
        val existing = dao.getById(id) ?: return Outcome.Failure(CategoryError.NOT_FOUND)
        if (existing.isDefault) return Outcome.Failure(CategoryError.DEFAULT_PROTECTED)
        if (dao.countTransactionsUsing(id) > 0) return Outcome.Failure(CategoryError.IN_USE)

        return try {
            if (dao.deleteById(id) == 0) Outcome.Failure(CategoryError.NOT_FOUND) else Outcome.Success(Unit)
        } catch (e: SQLiteConstraintException) {
            // A budget references this category, or a transaction was added after the check.
            Outcome.Failure(CategoryError.IN_USE)
        }
    }

    private fun validateName(name: String): CategoryError? = when {
        name.isEmpty() -> CategoryError.NAME_BLANK
        name.length > MAX_NAME_LENGTH -> CategoryError.NAME_TOO_LONG
        else -> null
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val DEFAULT_CUSTOM_ICON = "label"
    }
}
