package io.github.m201200.anime365.core

import android.content.Context
import androidx.room.Room
import io.github.m201200.anime365.core.api.ApiAddress
import io.github.m201200.anime365.core.api.createAnimeApi
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.BrowserLogin
import io.github.m201200.anime365.core.auth.TokenStore
import io.github.m201200.anime365.core.downloads.DownloadDatabase
import io.github.m201200.anime365.core.downloads.DownloadFiles
import io.github.m201200.anime365.core.downloads.DownloadMover
import io.github.m201200.anime365.core.downloads.EpisodeDownloader
import io.github.m201200.anime365.core.downloads.qualityMigration
import io.github.m201200.anime365.core.progress.Progress
import io.github.m201200.anime365.core.progress.ProgressDatabase
import io.github.m201200.anime365.core.progress.userIdMigration

class AnimeCore(context: Context) {
    private val apiAddress = ApiAddress(context)
    private val api = createAnimeApi(apiAddress)
    private val progressDatabase = Room
        .databaseBuilder(context, ProgressDatabase::class.java, "progress.db")
        .addMigrations(userIdMigration)
        .build()
    private val downloadDatabase = Room
        .databaseBuilder(context, DownloadDatabase::class.java, "downloads.db")
        .addMigrations(qualityMigration)
        .build()

    val account = Account(api, TokenStore(context))
    val catalog = Catalog(api, account)
    val userList = UserList(api, account)
    val watchNext = WatchNext(userList, account)
    val progress = Progress(progressDatabase.progress(), api, account)
    val downloads = downloadDatabase.downloads()
    val downloadFiles = DownloadFiles(context)
    val episodeDownloader = EpisodeDownloader(context, catalog, downloads, downloadFiles)
    val downloadMover = DownloadMover(downloads, downloadFiles)

    fun browserLogin() = BrowserLogin(apiAddress)
}
