package com.example.mpip_locationteam.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.ui.profile.ProfileEvent
import com.example.mpip_locationteam.ui.profile.ProfileViewModel

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfileEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                ProfileEvent.SignedOut -> onSignedOut()
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val profile = state.profile
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = profile?.displayName.orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!profile?.phoneNumber.isNullOrBlank()) {
                            Text(
                                text = profile?.phoneNumber.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text(profile?.role?.name ?: "UNSET") },
                        )
                    }
                }
            }

            if (profile?.role == UserRole.ELDERLY) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Caretaker Linking", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = viewModel::generateInviteCode,
                                enabled = !state.isActionLoading,
                            ) {
                                Text("Generate Invite Code")
                            }
                            state.activeInvite?.let { invite ->
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = invite.code,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(invite.code))
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (profile?.role == UserRole.CARETAKER) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Link Elderly Account", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = state.inviteCodeInput,
                                onValueChange = viewModel::onInviteCodeInputChange,
                                label = { Text("6-character Invite Code") },
                                singleLine = true,
                                enabled = !state.isActionLoading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = viewModel::redeemInviteCode,
                                enabled = !state.isActionLoading && state.inviteCodeInput.length == 6,
                            ) {
                                Text("Link Elderly Account")
                            }
                        }
                    }
                }
            }

            if (state.activeLinks.isNotEmpty()) {
                item {
                    Text("Active Links", style = MaterialTheme.typography.titleMedium)
                }
                items(state.activeLinks, key = { it.linkId }) { link ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = if (profile?.role == UserRole.ELDERLY) {
                                        link.caretakerName
                                    } else {
                                        link.elderlyName
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                link.relationshipLabel?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            TextButton(
                                onClick = { viewModel.revokeLink(link.linkId) },
                                enabled = !state.isActionLoading,
                            ) {
                                Text(
                                    if (profile?.role == UserRole.ELDERLY) "Revoke Access" else "Remove Link",
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = viewModel::signOut,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
