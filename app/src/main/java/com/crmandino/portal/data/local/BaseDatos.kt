package com.crmandino.portal.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/*
 * Base de datos local (Room) del Portal:
 *  - cache_json: última copia de cada listado descargado (catálogo, cotizaciones, tickets, ofertas...)
 *    → la app muestra datos aunque no haya conexión.
 *  - operaciones_pendientes: COLA de lo que el cliente hizo sin conexión (solicitar, aceptar, reportar...).
 *    Cada operación tiene su UUID: al reenviarla, el servidor no la duplica.
 */

@Entity(tableName = "cache_json")
data class CacheEntity(
    @PrimaryKey val clave: String,
    val json: String,
    val actualizadoEn: Long = System.currentTimeMillis()
)

@Entity(tableName = "operaciones_pendientes", indices = [Index(value = ["uuidOperacion"], unique = true)])
data class OperacionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uuidOperacion: String,
    val tipo: String,                 // ver TipoOperacion
    val payload: String,              // datos en JSON
    val descripcion: String,          // texto que ve el usuario
    val estado: String = EstadoOperacion.PENDIENTE,
    val intentos: Int = 0,
    val mensajeError: String? = null,
    val creadoEn: Long = System.currentTimeMillis()
)

object EstadoOperacion {
    const val PENDIENTE = "PENDIENTE"
    const val ENVIANDO = "ENVIANDO"
    const val ERROR = "ERROR"
}

object TipoOperacion {
    const val SOLICITAR_COTIZACION = "SOLICITAR_COTIZACION"
    const val RESPONDER_COTIZACION = "RESPONDER_COTIZACION"
    const val CREAR_SERVICIO = "CREAR_SERVICIO"
    const val ESTADO_SERVICIO = "ESTADO_SERVICIO"
    const val CALIFICAR = "CALIFICAR"
    const val ME_INTERESA = "ME_INTERESA"
    const val PERFIL = "PERFIL"
}

@Dao
interface CacheDao {
    @Query("SELECT * FROM cache_json WHERE clave = :clave")
    fun observar(clave: String): Flow<CacheEntity?>

    @Query("SELECT * FROM cache_json WHERE clave = :clave")
    suspend fun leer(clave: String): CacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(cache: CacheEntity)

    @Query("DELETE FROM cache_json")
    suspend fun borrarTodo()
}

@Dao
interface OperacionDao {
    @Insert
    suspend fun insertar(op: OperacionEntity): Long

    @Update
    suspend fun actualizar(op: OperacionEntity)

    @Query("DELETE FROM operaciones_pendientes WHERE id = :id")
    suspend fun eliminar(id: Int)

    @Query("SELECT * FROM operaciones_pendientes WHERE id = :id")
    suspend fun porId(id: Int): OperacionEntity?

    @Query("SELECT * FROM operaciones_pendientes WHERE estado != 'ERROR' ORDER BY id")
    suspend fun paraEnviar(): List<OperacionEntity>

    @Query("SELECT * FROM operaciones_pendientes ORDER BY id")
    fun observarTodas(): Flow<List<OperacionEntity>>

    @Query("UPDATE operaciones_pendientes SET estado = 'PENDIENTE' WHERE estado = 'ENVIANDO'")
    suspend fun reiniciarEnviando()

    @Query("DELETE FROM operaciones_pendientes")
    suspend fun borrarTodo()
}

@Database(entities = [CacheEntity::class, OperacionEntity::class], version = 1, exportSchema = false)
abstract class BaseDatos : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
    abstract fun operacionDao(): OperacionDao

    companion object {
        @Volatile
        private var INSTANCIA: BaseDatos? = null

        fun obtener(context: Context): BaseDatos = INSTANCIA ?: synchronized(this) {
            INSTANCIA ?: Room.databaseBuilder(context.applicationContext, BaseDatos::class.java, "crm_portal.db")
                .build().also { INSTANCIA = it }
        }
    }
}
