package uz.muzaffariy.btstask.core.base

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest {
    private data class CounterState(
        val count: Int = 0,
    ) : BaseState

    private data object CounterIntent : BaseIntent

    private data class CounterEvent(
        val value: Int,
    ) : BaseEvent

    private class CounterViewModel : BaseViewModel<CounterState, CounterIntent, CounterEvent>(CounterState()) {
        override fun onIntent(intent: CounterIntent) = Unit

        fun increment(by: Int) = updateState { copy(count = count + by) }

        fun emit(value: Int) = sendEvent(CounterEvent(value))
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is exposed through state`() {
        val viewModel = CounterViewModel()

        assertEquals(CounterState(count = 0), viewModel.state.value)
    }

    @Test
    fun `updateState applies the reducer to the current state`() {
        val viewModel = CounterViewModel()

        viewModel.increment(2)
        viewModel.increment(3)

        assertEquals(CounterState(count = 5), viewModel.state.value)
    }

    @Test
    fun `event sent before collection is buffered and delivered once collection starts`() =
        runTest {
            val viewModel = CounterViewModel()
            viewModel.emit(7)
            advanceUntilIdle()

            val received = mutableListOf<CounterEvent>()
            backgroundScope.launch { viewModel.events.collect { received += it } }
            runCurrent()

            assertEquals(listOf(CounterEvent(7)), received)
        }

    @Test
    fun `event is delivered once and not replayed to a later collection`() =
        runTest {
            val viewModel = CounterViewModel()
            viewModel.emit(1)
            advanceUntilIdle()
            val firstDelivery = viewModel.events.first()

            val secondCollection = mutableListOf<CounterEvent>()
            backgroundScope.launch { viewModel.events.collect { secondCollection += it } }
            runCurrent()

            assertEquals(CounterEvent(1), firstDelivery)
            assertEquals(emptyList(), secondCollection)
        }
}
