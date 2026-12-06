package uz.muzaffariy.btstask.core.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base class of every screen ViewModel.
 *
 * The UI renders only from [state], sends everything through [onIntent] and reacts to one-off [events].
 */
abstract class BaseViewModel<State : BaseState, Intent : BaseIntent, Event : BaseEvent>(
    initialState: State,
) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState)
    private val eventChannel = Channel<Event>(Channel.BUFFERED)

    /** Current screen state. */
    val state: StateFlow<State> = mutableState.asStateFlow()

    /** One-off events; each event is delivered to a single collector and is never replayed. */
    val events: Flow<Event> = eventChannel.receiveAsFlow()

    protected val currentState: State
        get() = mutableState.value

    /** Single entry point for all UI input. */
    abstract fun onIntent(intent: Intent)

    /** Atomically applies [reduce] to the current state. */
    protected fun updateState(reduce: State.() -> State) {
        mutableState.update { it.reduce() }
    }

    protected fun sendEvent(event: Event) {
        viewModelScope.launch { eventChannel.send(event) }
    }
}
