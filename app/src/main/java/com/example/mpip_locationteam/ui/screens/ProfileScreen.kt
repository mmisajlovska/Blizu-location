package com.example.mpip_locationteam.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mpip_locationteam.domain.model.UserRole
import com.example.mpip_locationteam.ui.profile.ProfileEvent
import com.example.mpip_locationteam.ui.profile.ProfileViewModel
import com.example.mpip_locationteam.ui.profile.generateInviteQrBitmap
import com.example.mpip_locationteam.ui.profile.shareInviteCode
import com.example.mpip_locationteam.ui.profile.startInviteQrScan

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var linkIdToRemove by remember { mutableStateOf<String?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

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

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Edit Profile", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.editDisplayName,
                            onValueChange = viewModel::onEditDisplayNameChange,
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.editPhoneNumber,
                            onValueChange = viewModel::onEditPhoneNumberChange,
                            label = { Text("Phone Number") },
                            placeholder = { Text("070 123 456 or +389 70 123 456") },
                            isError = state.editPhoneError != null,
                            supportingText = state.editPhoneError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (profile?.role == UserRole.ELDERLY) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = state.editPreferredName,
                                onValueChange = viewModel::onEditPreferredNameChange,
                                label = { Text("Preferred Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = viewModel::saveProfile,
                            enabled = !state.isActionLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Save Profile")
                        }
                    }
                }
            }

            if (state.isEmailPasswordUser) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Change Password", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentPassword,
                                onValueChange = { currentPassword = it },
                                label = { Text("Current Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = { Text("Confirm New Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    viewModel.changePassword(currentPassword, newPassword, confirmPassword)
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                },
                                enabled = !state.isActionLoading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Update Password")
                            }
                        }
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
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Generate Invite Code")
                            }
                            state.activeInvite?.let { invite ->
                                val qrBitmap = remember(invite.code) {
                                    generateInviteQrBitmap(invite.code, sizePx = 512)
                                }
                                val elderlyName = profile.preferredName?.takeIf { it.isNotBlank() }
                                    ?: profile.displayName
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = invite.code,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(invite.code))
                                        viewModel.showMessage("Invite code copied.")
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code")
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        shareInviteCode(context, elderlyName, invite.code)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Share")
                                }
                                qrBitmap?.let { bitmap ->
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(12.dp),
                                            tonalElevation = 2.dp,
                                            modifier = Modifier.clickable { showQrDialog = true },
                                        ) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = "Invite QR code for ${invite.code}",
                                                modifier = Modifier
                                                    .size(180.dp)
                                                    .padding(8.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Caretaker can scan this QR code (tap to enlarge)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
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
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = viewModel::redeemInviteCode,
                                    enabled = !state.isActionLoading && state.inviteCodeInput.length == 6,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Link Account", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        startInviteQrScan(
                                            context = context,
                                            onCodeScanned = viewModel::onQrCodeScanned,
                                            onError = viewModel::showMessage,
                                        )
                                    },
                                    enabled = !state.isActionLoading,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Outlined.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scan QR", maxLines = 1)
                                }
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
                                onClick = { linkIdToRemove = link.linkId },
                                enabled = !state.isActionLoading,
                            ) {
                                Text("Remove Link")
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showSignOutDialog = true },
                    enabled = !state.isActionLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Sign Out")
                }
            }

            item {
                Button(
                    onClick = {
                        deleteConfirmText = ""
                        showDeleteAccountDialog = true
                    },
                    enabled = !state.isActionLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Delete Account")
                }
            }
        }
    }

    linkIdToRemove?.let { linkId ->
        AlertDialog(
            onDismissRequest = { linkIdToRemove = null },
            title = { Text("Remove Link") },
            text = { Text("Are you sure you want to remove this linked account?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        linkIdToRemove = null
                        viewModel.revokeLink(linkId)
                    },
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { linkIdToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out") },
            text = { Text("Are you sure you want to sign out? Location tracking will stop.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        viewModel.signOut(context)
                    },
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account") },
            text = {
                Column {
                    Text("This action is permanent and will delete your account and associated data. Type DELETE to confirm.")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        label = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        viewModel.deleteAccount(context)
                    },
                    enabled = deleteConfirmText == "DELETE" && !state.isActionLoading,
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showQrDialog) {
        val invite = state.activeInvite
        val dialogQrBitmap = remember(invite?.code) {
            invite?.code?.let { generateInviteQrBitmap(it, sizePx = 768) }
        }
        if (invite != null && dialogQrBitmap != null) {
            AlertDialog(
                onDismissRequest = { showQrDialog = false },
                title = { Text("Scan to Connect") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Image(
                                bitmap = dialogQrBitmap.asImageBitmap(),
                                contentDescription = "Enlarged invite QR code for ${invite.code}",
                                modifier = Modifier
                                    .size(240.dp)
                                    .padding(10.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = invite.code,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ask your caretaker to open Blizu > Profile > Scan QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showQrDialog = false }) {
                        Text("Close")
                    }
                },
            )
        } else {
            showQrDialog = false
        }
    }
}
