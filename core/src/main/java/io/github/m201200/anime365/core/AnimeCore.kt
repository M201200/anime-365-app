package io.github.m201200.anime365.core

import android.content.Context
import androidx.room.Room
import io.github.m201200.anime365.core.api.createAnimeApi
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.TokenStore
import io.github.m201200.anime365.core.progress.Progress
import io.github.m201200.anime365.core.progress.ProgressDatabase
import io.github.m201200.anime365.core.progress.userIdMigration

class AnimeCore(context: Context) {
    private val api = createAnimeApi()
    private val database = Room
        .databaseBuilder(context, ProgressDatabase::class.java, "progress.db")
        .addMigrations(userIdMigration)
        .build()

    val account = Account(api, TokenStore(context))
    val catalog = Catalog(api, account)
    val userList = UserList(api, account)
    val progress = Progress(database.progress(), api, account)
}
