package com.example.mpip_locationteam.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.ui.home.HomeViewModel

@Composable
fun HomeScreen(
    onGoToProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    if (state.isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val profile = state.profile
    val greetingName = profile?.preferredName?.takeIf { it.isNotBlank() }
        ?: profile?.displayName?.takeIf { it.isNotBlank() }
        ?: "there"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Hello, $greetingName",
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (profile?.role == UserRole.ELDERLY) "Elderly Dashboard" else "Caretaker Dashboard",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (profile?.role == UserRole.ELDERLY) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (state.activeLinks.isEmpty()) {
                                "No caretaker linked yet"
                            } else {
                                "Linked Caretakers: ${state.activeLinks.size}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (state.activeLinks.isEmpty()) {
                                "Generate an invite code in your Profile to link a caretaker."
                            } else {
                                state.activeLinks.joinToString { it.caretakerName }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (state.activeLinks.isEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onGoToProfile) {
                                Text("Go to Profile")
                            }
                        }
                    }
                }
            }
        } else {
            if (state.activeLinks.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("No elderly accounts linked", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Enter an invite code in your Profile to link an elderly account.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onGoToProfile) {
                                Text("Link in Profile")
                            }
                        }
                    }
                }
            } else {
                items(state.activeLinks, key = { it.linkId }) { link ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = link.elderlyName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Status: ${link.status.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
