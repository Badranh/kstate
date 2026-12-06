package dev.kstate.sample.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kstate.sdk.inspectable
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class Profile(
    val name: String,
    val bio: String,
    val posts: List<String>,
)

class ProfileUnavailable(
    override val message: String,
) : Exception(message)

/** Where the profile comes from; [failing] lets the sample show its error screen on demand. */
fun interface ProfileSource {
    suspend fun fetch(failing: Boolean): Profile
}

/** A network call that takes a moment, so the loading screen is seen. */
class SampleProfileSource : ProfileSource {
    override suspend fun fetch(failing: Boolean): Profile {
        delay(LOAD_MILLIS)
        if (failing) throw ProfileUnavailable("The server didn't answer. Check your connection.")
        return Profile(
            name = "Ada Lovelace",
            bio = "Writes programs for an engine that isn't built yet.",
            posts = listOf("Notes on the Analytical Engine", "Bernoulli numbers, step by step"),
        )
    }

    private companion object {
        const val LOAD_MILLIS = 1_200L
    }
}

/**
 * The whole screen is one sealed state, as in many apps. No @Serializable: Android shows it through
 * reflection. From Kstate, write any case into it: Content while it loads, Error while it shows.
 */
sealed interface ProfileState {
    data object Loading : ProfileState

    data class Content(
        val name: String,
        val bio: String,
        val posts: List<String>,
    ) : ProfileState

    data class Error(
        val message: String,
    ) : ProfileState
}

class ProfileViewModel(
    private val source: ProfileSource = SampleProfileSource(),
) : ViewModel() {
    private val mutableState = MutableStateFlow<ProfileState>(ProfileState.Loading)
    private var loading: Job? = null

    val state: StateFlow<ProfileState> =
        mutableState.asStateFlow().inspectable(viewModelScope, "Profile", writeThrough = { mutableState.value = it })

    init {
        reload()
    }

    fun reload(failing: Boolean = false) {
        loading?.cancel()
        mutableState.value = ProfileState.Loading
        loading =
            viewModelScope.launch {
                mutableState.value =
                    try {
                        source.fetch(failing).let { ProfileState.Content(it.name, it.bio, it.posts) }
                    } catch (unavailable: ProfileUnavailable) {
                        ProfileState.Error(unavailable.message)
                    }
            }
    }
}
