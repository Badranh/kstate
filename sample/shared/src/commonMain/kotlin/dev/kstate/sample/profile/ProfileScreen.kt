package dev.kstate.sample.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel { ProfileViewModel() },
) {
    val state by viewModel.state.collectAsState()
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val shown = state) {
            ProfileState.Loading -> {
                CircularProgressIndicator()
                Text("Loading the profile…")
            }

            is ProfileState.Content -> {
                Content(shown, onReload = { viewModel.reload() }, onFail = { viewModel.reload(failing = true) })
            }

            is ProfileState.Error -> {
                Text("Something went wrong", style = MaterialTheme.typography.titleLarge)
                Text(shown.message, textAlign = TextAlign.Center)
                Button(onClick = { viewModel.reload() }) { Text("Retry") }
            }
        }
    }
}

@Composable
private fun Content(
    content: ProfileState.Content,
    onReload: () -> Unit,
    onFail: () -> Unit,
) {
    Text(content.name, style = MaterialTheme.typography.headlineMedium)
    Text(content.bio, textAlign = TextAlign.Center)
    content.posts.forEach { Text("• $it") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onFail) { Text("Load with error") }
        Button(onClick = onReload) { Text("Reload") }
    }
}
