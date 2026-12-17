package com.personallife.app.core.data.you

import androidx.room.*
import kotlinx.coroutines.flow.Flow

interface FavoriteContactRepository {
    fun observe(): Flow<List<FavoriteContact>>
    suspend fun save(contact: FavoriteContact): Long
    suspend fun delete(id: Long)
}

@Dao
interface FavoriteContactDao : FavoriteContactRepository {
    @Query("SELECT * FROM favorite_contacts ORDER BY name, id")
    override fun observe(): Flow<List<FavoriteContact>>

    @Upsert
    override suspend fun save(contact: FavoriteContact): Long

    @Query("DELETE FROM favorite_contacts WHERE id=:id")
    override suspend fun delete(id: Long)
}
