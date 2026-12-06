package uz.muzaffariy.btstask.presentation.feature.orderlist

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.muzaffariy.btstask.fake.FakeOrderRepository
import uz.muzaffariy.btstask.presentation.mapper.OrderUiMapper
import uz.muzaffariy.btstask.presentation.mapper.domainOrder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OrderListViewModelTest {
    private val repository = FakeOrderRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = OrderListViewModel(repository, OrderUiMapper())

    @Test
    fun `initial state is loading`() =
        runTest {
            val viewModel = viewModel()

            assertTrue(viewModel.state.value.isLoading)
        }

    @Test
    fun `orders are shown after loading`() =
        runTest {
            repository.setOrders(listOf(domainOrder(id = 1), domainOrder(id = 2, number = "F00002")))
            val viewModel = viewModel()

            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.isLoading)
            assertEquals(listOf(1L, 2L), state.orders.map { it.id })
        }

    @Test
    fun `empty repository shows empty list state`() =
        runTest {
            repository.setOrders(emptyList())
            val viewModel = viewModel()

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isEmptyList)
            assertFalse(viewModel.state.value.isNothingFound)
        }

    @Test
    fun `search query is not applied before debounce elapses`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F1"))
            advanceTimeBy(299)
            runCurrent()

            assertFalse("F1" in repository.observedQueries)
        }

    @Test
    fun `search query is applied after debounce`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F1"))
            advanceTimeBy(301)
            runCurrent()

            assertTrue("F1" in repository.observedQueries)
        }

    @Test
    fun `only the last query typed within the debounce window is applied`() =
        runTest {
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F"))
            advanceTimeBy(100)
            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F1"))
            advanceUntilIdle()

            assertEquals(listOf("", "F1"), repository.observedQueries)
        }

    @Test
    fun `clearing the query applies immediately`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F1"))
            advanceUntilIdle()
            repository.observedQueries.clear()

            viewModel.onIntent(OrderListIntent.SearchQueryChanged(""))
            runCurrent()

            assertEquals(listOf(""), repository.observedQueries)
        }

    @Test
    fun `search without matches shows nothing found`() =
        runTest {
            repository.setOrders(emptyList(), query = "zzz")
            val viewModel = viewModel()

            viewModel.onIntent(OrderListIntent.SearchQueryChanged("zzz"))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isNothingFound)
            assertFalse(viewModel.state.value.isEmptyList)
        }

    @Test
    fun `repository failure shows error state`() =
        runTest {
            repository.observeFailure = IllegalStateException("db")
            val viewModel = viewModel()

            advanceUntilIdle()

            assertTrue(viewModel.state.value.hasError)
            assertFalse(viewModel.state.value.isLoading)
        }

    @Test
    fun `retry resubscribes and shows orders`() =
        runTest {
            repository.observeFailure = IllegalStateException("db")
            val viewModel = viewModel()
            advanceUntilIdle()
            repository.observeFailure = null
            repository.setOrders(listOf(domainOrder(id = 7)))

            viewModel.onIntent(OrderListIntent.RetryClicked)
            advanceUntilIdle()

            val state = viewModel.state.value
            assertFalse(state.hasError)
            assertEquals(listOf(7L), state.orders.map { it.id })
        }

    @Test
    fun `search opened activates search`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(OrderListIntent.SearchOpened)

            assertTrue(viewModel.state.value.isSearchActive)
        }

    @Test
    fun `search closed clears query and deactivates search`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onIntent(OrderListIntent.SearchOpened)
            viewModel.onIntent(OrderListIntent.SearchQueryChanged("F1"))

            viewModel.onIntent(OrderListIntent.SearchClosed)

            assertFalse(viewModel.state.value.isSearchActive)
            assertEquals("", viewModel.state.value.query)
        }

    @Test
    fun `order click emits navigation event`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onIntent(OrderListIntent.OrderClicked(42L))
            advanceUntilIdle()

            assertEquals(OrderListEvent.NavigateToOrderDetails(42L), viewModel.events.first())
        }
}
