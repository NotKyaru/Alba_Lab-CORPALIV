package com.corpaliv.albalab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Perfil::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun perfilDao(): PerfilDao

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        // Una sola base para toda la app (archivo "corpaliv.db" en el almacenamiento interno).
        fun obtener(context: Context): AppDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "corpaliv.db")
                .build()
                .also { instancia = it }
        }
    }
}
