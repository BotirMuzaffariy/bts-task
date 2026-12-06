package uz.muzaffariy.btstask.di

import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import uz.muzaffariy.btstask.data.local.OrderDao
import uz.muzaffariy.btstask.domain.repository.OrderRepository
import uz.muzaffariy.btstask.domain.service.OrderNumberGenerator
import uz.muzaffariy.btstask.domain.usecase.CreateOrderUseCase
import uz.muzaffariy.btstask.fake.FakeOrderDao
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.time.Clock

class SharedModulesTest {
    private lateinit var fakeDao: FakeOrderDao
    private lateinit var app: KoinApplication

    @BeforeTest
    fun setUp() {
        fakeDao = FakeOrderDao()
        val testOverrides = module { single<OrderDao> { fakeDao } }
        // Isolated graph (no startKoin); later modules override earlier definitions of the same type.
        app = koinApplication { modules(sharedModules + testOverrides) }
    }

    @AfterTest
    fun tearDown() {
        app.close()
    }

    @Test
    fun `order dao is replaced by the test override`() {
        assertSame(fakeDao, app.koin.get<OrderDao>())
    }

    @Test
    fun `order repository resolves`() {
        assertNotNull(app.koin.get<OrderRepository>())
    }

    @Test
    fun `order repository is a singleton`() {
        val first = app.koin.get<OrderRepository>()
        val second = app.koin.get<OrderRepository>()

        assertSame(first, second)
    }

    @Test
    fun `create order use case resolves`() {
        assertNotNull(app.koin.get<CreateOrderUseCase>())
    }

    @Test
    fun `create order use case is a factory returning a new instance each time`() {
        val first = app.koin.get<CreateOrderUseCase>()
        val second = app.koin.get<CreateOrderUseCase>()

        assertNotSame(first, second)
    }

    @Test
    fun `clock resolves`() {
        assertNotNull(app.koin.get<Clock>())
    }

    @Test
    fun `order number generator resolves`() {
        assertNotNull(app.koin.get<OrderNumberGenerator>())
    }
}
