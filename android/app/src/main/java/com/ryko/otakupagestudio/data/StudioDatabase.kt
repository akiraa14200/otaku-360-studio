package com.ryko.otakupagestudio.data

import android.content.Context
import androidx.room.Room

object StudioDatabase {
    @Volatile private var instance: ProjectDatabase? = null

    fun get(context: Context): ProjectDatabase = instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
            context.applicationContext,
            ProjectDatabase::class.java,
            "otaku-page-studio.db"
        ).build().also { instance = it }
    }
}
