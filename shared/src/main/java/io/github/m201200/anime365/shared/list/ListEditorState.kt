package io.github.m201200.anime365.shared.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.errorText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val MAX_EPISODES = 9999

class ListEditorState(
    private val services: AppServices,
    private val scope: CoroutineScope,
    val entry: ListEntry,
    val episodeTotal: Int,
    private val onFailed: (ListEditorState) -> Unit,
    private val onChanged: (ListEntry?) -> Unit,
) {
    private val initialComment = entry.comment.orEmpty()

    var status by mutableStateOf(entry.status)
    var score by mutableIntStateOf(entry.score)
    var episodes by mutableIntStateOf(entry.episodes)
    var comment by mutableStateOf(initialComment)
    var isBusy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    val canAddEpisode: Boolean
        get() = episodes < if (episodeTotal > 0) episodeTotal else MAX_EPISODES
    val hasChanges: Boolean
        get() = status != entry.status ||
            score != entry.score ||
            episodes != entry.episodes ||
            comment != initialComment

    fun save() = submit {
        services.core.userList.change(
            entry.seriesId,
            status = status.takeIf { it != entry.status },
            episodes = episodes.takeIf { it != entry.episodes },
            score = score.takeIf { it != entry.score },
            comment = comment.takeIf { it != initialComment },
        )
    }

    fun remove() = submit {
        services.core.userList.remove(entry.seriesId)
        null
    }

    private fun submit(action: suspend () -> ListEntry?) {
        if (isBusy) return
        isBusy = true
        error = null
        scope.launch {
            try {
                onChanged(action())
            } catch (failure: ApiException) {
                if (failure.kind == ApiErrorKind.ACCESS_DENIED) services.session.verify()
                error = errorText(failure)
                onFailed(this@ListEditorState)
            }
            isBusy = false
        }
    }
}
