package uz.muzaffariy.btstask.core.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * Collects [events] only while the lifecycle is at least STARTED, so events are neither handled in the
 * background nor handled twice after a configuration change.
 */
@Composable
fun <Event> CollectEvents(
    events: Flow<Event>,
    onEvent: suspend (Event) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnEvent by rememberUpdatedState(onEvent)
    LaunchedEffect(events, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            events.collect { latestOnEvent(it) }
        }
    }
}
