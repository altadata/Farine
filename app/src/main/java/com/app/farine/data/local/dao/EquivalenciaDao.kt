package com.app.farine.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.app.farine.data.local.entity.EquivalenciaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EquivalenciaDao {
    @Query("SELECT * FROM equivalencias ORDER BY unidad ASC, ingrediente ASC, region ASC")
    fun observeAll(): Flow<List<EquivalenciaEntity>>

    @Query("SELECT * FROM equivalencias")
    suspend fun getAllOnce(): List<EquivalenciaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: EquivalenciaEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<EquivalenciaEntity>)

    @Update
    suspend fun update(item: EquivalenciaEntity)

    @Delete
    suspend fun delete(item: EquivalenciaEntity)
}

fun resolverGramosEquivalencia(
    cantidad: Double,
    unidad: String,
    ingrediente: String,
    regionPreferida: String,
    equivalencias: List<EquivalenciaEntity>
): Double? {
    val u = unidad.trim()
    val ing = ingrediente.trim()
    val reg = regionPreferida.trim()
    val match = equivalencias.firstOrNull {
        it.unidad.equals(u, ignoreCase = true) && it.ingrediente.equals(ing, ignoreCase = true) && it.region.equals(reg, ignoreCase = true)
    } ?: equivalencias.firstOrNull {
        it.unidad.equals(u, ignoreCase = true) && it.ingrediente.equals(ing, ignoreCase = true)
    } ?: equivalencias.firstOrNull {
        it.unidad.equals(u, ignoreCase = true) && it.ingrediente.equals("General", ignoreCase = true) && it.region.equals(reg, ignoreCase = true)
    } ?: equivalencias.firstOrNull {
        it.unidad.equals(u, ignoreCase = true) && it.ingrediente.equals("General", ignoreCase = true)
    }
    return match?.let { cantidad * it.gramos }
}
