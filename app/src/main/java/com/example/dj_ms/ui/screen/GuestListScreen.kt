package com.example.dj_ms.ui.screen

import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dj_ms.model.GuestLanguage
import com.example.dj_ms.model.GuestMessage
import com.example.dj_ms.model.HostSettings
import com.example.dj_ms.ui.strings.djStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestListScreen(
    hostSettings: HostSettings,
    messages: List<GuestMessage>,
    onUpdateSettings: (HostSettings) -> Unit,
    onSendSmsReply: (String, String) -> Unit,
    onBack: () -> Unit,
    appLanguage: GuestLanguage = GuestLanguage.ENGLISH,
    modifier: Modifier = Modifier
) {
    val s = remember(appLanguage) { djStrings(appLanguage) }
    val context = LocalContext.current
    var manualInput by remember { mutableStateOf("") }
    var pendingRemovalGuest by remember { mutableStateOf<String?>(null) }
    var pendingRenameGuest by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }

    pendingRenameGuest?.let { oldGuest ->
        AlertDialog(
            onDismissRequest = { pendingRenameGuest = null },
            title = {
                Text(
                    text = if (appLanguage == GuestLanguage.DANISH) "Omdøb gæst / ændr kaldenavn" else "Rename guest / edit nickname",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (appLanguage == GuestLanguage.DANISH) {
                            "Angiv det nye kaldenavn for denne gæst. Unikt ID og historik bevares."
                        } else {
                            "Enter the new nickname for this guest. Unique ID and history are preserved."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newName = renameInput.trim()
                        if (newName.isNotBlank()) {
                            val updated = hostSettings.confirmedGuests.map {
                                if (it == oldGuest) newName else it
                            }
                            onUpdateSettings(hostSettings.copy(confirmedGuests = updated))
                        }
                        pendingRenameGuest = null
                    }
                ) {
                    Text(if (appLanguage == GuestLanguage.DANISH) "Gem kaldenavn" else "Save Nickname")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenameGuest = null }) {
                    Text(if (appLanguage == GuestLanguage.DANISH) "Annuller" else "Cancel")
                }
            }
        )
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val cursor = context.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.Contacts._ID,
                        ContactsContract.Contacts.DISPLAY_NAME,
                        ContactsContract.Contacts.HAS_PHONE_NUMBER
                    ),
                    null, null, null
                )
                cursor?.use { c ->
                    if (c.moveToFirst()) {
                        val idIndex = c.getColumnIndex(ContactsContract.Contacts._ID)
                        val nameIndex = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        val hasPhoneIndex = c.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)

                        val id = if (idIndex >= 0) c.getString(idIndex) else ""
                        val name = if (nameIndex >= 0) c.getString(nameIndex) else "Gæst"
                        val hasPhone = if (hasPhoneIndex >= 0) c.getInt(hasPhoneIndex) == 1 else false

                        var phoneNumber = ""
                        if (hasPhone && id.isNotBlank()) {
                            val phoneCursor = context.contentResolver.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                                arrayOf(id),
                                null
                            )
                            phoneCursor?.use { pc ->
                                if (pc.moveToFirst()) {
                                    val numIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                    if (numIdx >= 0) {
                                        phoneNumber = pc.getString(numIdx).orEmpty()
                                    }
                                }
                            }
                        }

                        val guestToAdd = if (phoneNumber.isNotBlank()) "${name.trim()} (${phoneNumber.trim()})" else name.trim()
                        val recipient = phoneNumber.ifBlank { name }
                        if (guestToAdd.isNotBlank() && guestToAdd !in hostSettings.confirmedGuests) {
                            val updated = hostSettings.confirmedGuests + guestToAdd
                            onUpdateSettings(hostSettings.copy(confirmedGuests = updated))
                            if (recipient.isNotBlank()) {
                                onSendSmsReply(recipient, s.guestApprovalSmsMessage(name))
                            }
                        }
                    }
                }
            }
        }
    }

    pendingRemovalGuest?.let { guestName ->
        AlertDialog(
            onDismissRequest = { pendingRemovalGuest = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = if (appLanguage == GuestLanguage.DANISH) "Forsigtig — Fjern gæst?" else "Caution — Remove Guest?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (appLanguage == GuestLanguage.DANISH) {
                        "Er du sikker på, at du vil fjerne '$guestName' fra gæstelisten? Vær opmærksom på at sikre dig, om de reelt var inviteret, så de ikke fjernes ved en fejl. (Der sendes ingen afvisnings-SMS)."
                    } else {
                        "Are you sure you want to remove '$guestName' from the guest list? Please ensure they were not invited before removing! (No rejection text will be sent)."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = hostSettings.confirmedGuests.filterNot { it == guestName }
                        onUpdateSettings(hostSettings.copy(confirmedGuests = updated))
                        pendingRemovalGuest = null
                    }
                ) {
                    Text(
                        text = s.removeGuestAction,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemovalGuest = null }) {
                    Text(text = if (appLanguage == GuestLanguage.DANISH) "Annuller" else "Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(s.guestListTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = s.guestListSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Manual Permit Input Card & Contact Picker
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (appLanguage == GuestLanguage.DANISH) "Godkend nyt telefonnummer / gæst" else "Permit new phone number / guest",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = manualInput,
                                onValueChange = { manualInput = it },
                                placeholder = {
                                    Text(if (appLanguage == GuestLanguage.DANISH) "Tlf.nr. eller navn..." else "Phone nr. or name...")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val input = manualInput.trim()
                                    if (input.isNotBlank() && input !in hostSettings.confirmedGuests) {
                                        val updated = hostSettings.confirmedGuests + input
                                        onUpdateSettings(hostSettings.copy(confirmedGuests = updated))
                                        onSendSmsReply(input, s.guestApprovalSmsMessage(input))
                                        manualInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(s.addGuestAction, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    contactPickerLauncher.launch(null)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (appLanguage == GuestLanguage.DANISH) "Vælg fra telefonens kontakter 📇" else "Pick from Phone Contacts 📇",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Confirmed Guests Section
            item {
                Text(
                    text = s.confirmedGuestsHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            if (hostSettings.confirmedGuests.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = s.guestListEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(hostSettings.confirmedGuests) { guestName ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text(text = guestName.substringBefore("(").trim(), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        renameInput = guestName.substringBefore("(").trim()
                                        pendingRenameGuest = guestName
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Nickname", tint = MaterialTheme.colorScheme.primary)
                                }
                                TextButton(
                                    onClick = { pendingRemovalGuest = guestName }
                                ) {
                                    Text(s.removeGuestAction, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = s.recentSmsSendersHeader,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            val recentSenders = messages.distinctBy { it.senderPhone }
                .filter { msg -> msg.guestName !in hostSettings.confirmedGuests && msg.senderPhone !in hostSettings.confirmedGuests }

            if (recentSenders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ingen nye SMS-afsendere endnu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(recentSenders) { msg ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = msg.guestName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "\"${msg.rawText}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    val nameToAdd = msg.guestName.ifBlank { msg.senderPhone }
                                    if (nameToAdd !in hostSettings.confirmedGuests) {
                                        val updated = hostSettings.confirmedGuests + nameToAdd
                                        onUpdateSettings(hostSettings.copy(confirmedGuests = updated))
                                        onSendSmsReply(msg.senderPhone, s.guestApprovalSmsMessage(nameToAdd))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(s.addGuestAction, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
