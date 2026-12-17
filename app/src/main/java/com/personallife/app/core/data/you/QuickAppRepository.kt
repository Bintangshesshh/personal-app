package com.personallife.app.core.data.you

import androidx.room.*
import kotlinx.coroutines.flow.Flow

interface QuickAppRepository {
    fun observe(): Flow<List<QuickApp>>
    suspend fun save(app: QuickApp): Long
    suspend fun reorder(apps: List<QuickApp>)
    suspend fun delete(id: Long)
}

@Dao
interface QuickAppDao : QuickAppRepository {
    @Query("SELECT * FROM quick_apps ORDER BY position, id")
    override fun observe(): Flow<List<QuickApp>>

    @Upsert
    override suspend fun save(app: QuickApp): Long

    @Transaction
    override suspend fun reorder(apps: List<QuickApp>) {
        updateOrder(apps.mapIndexed { index, app -> app.copy(position = index) })
    }

    @Query("DELETE FROM quick_apps WHERE id=:id")
    override suspend fun delete(id: Long)

    @Update
    suspend fun updateOrder(apps: List<QuickApp>)
}
