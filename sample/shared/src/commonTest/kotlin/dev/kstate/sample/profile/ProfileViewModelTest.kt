package dev.kstate.sample.profile

import dev.kstate.sample.profile.ProfileState.Content
import dev.kstate.sample.profile.ProfileState.Error
import dev.kstate.sample.profile.ProfileState.Loading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val ada = Profile("Ada", "Writes the first programs.", listOf("Notes on the engine"))

    /** Answers with [ada], or fails when asked to. */
    private val source = ProfileSource { failing -> if (failing) throw ProfileUnavailable("No signal") else ada }

    @BeforeTest
    fun mainIsTheTestDispatcher() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun startsLoadingThenShowsTheProfile() =
        runTest(dispatcher) {
            val viewModel = ProfileViewModel(source)
            assertEquals(Loading, viewModel.state.value)

            advanceUntilIdle()

            assertEquals(Content(ada.name, ada.bio, ada.posts), viewModel.state.value)
        }

    @Test
    fun aFailedLoadShowsWhy() =
        runTest(dispatcher) {
            val viewModel = ProfileViewModel(source)
            advanceUntilIdle()

            viewModel.reload(failing = true)
            assertEquals(Loading, viewModel.state.value)
            advanceUntilIdle()

            assertEquals(Error("No signal"), viewModel.state.value)
        }

    @Test
    fun retryingAfterAnErrorShowsTheProfileAgain() =
        runTest(dispatcher) {
            val viewModel = ProfileViewModel(source)
            viewModel.reload(failing = true)
            advanceUntilIdle()

            viewModel.reload()
            advanceUntilIdle()

            assertEquals(Content(ada.name, ada.bio, ada.posts), viewModel.state.value)
        }
}
