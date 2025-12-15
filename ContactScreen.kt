package com.example.telefonrehberi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContactScreen(
    state: ContactState,
    onEvent: (ContactEvent) -> Unit
) {
    // EĞER BİR KİŞİ SEÇİLDİYSE DÜZENLEME EKRANINI GÖSTER
    if (state.selectedContact != null) {
        EditContactScreen(
            contact = state.selectedContact,
            onEvent = onEvent
        )
    } else {
        // AKSİ HALDE ANA LİSTEYİ GÖSTER
        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Rehberim",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { onEvent(ContactEvent.SetSearchQuery(it)) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Kişi ara...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        singleLine = true
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { onEvent(ContactEvent.ShowDialog) }) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Kişi Ekle")
                }
            }
        ) { padding ->

            if (state.isAddingContact) {
                AddContactDialog(state = state, onEvent = onEvent)
            }

            LazyColumn(
                contentPadding = padding,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                state.groupedContacts.forEach { (initial, contactsForChar) ->
                    stickyHeader {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = initial.toString(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    items(contactsForChar) { contact ->
                        ContactItem(contact = contact, onEvent = onEvent)
                        HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
                    }
                }
            }
        }
    }
}

// --- YENİ EKLENEN DÜZENLEME EKRANI ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditContactScreen(
    contact: Contact,
    onEvent: (ContactEvent) -> Unit
) {
    // Fiziksel geri tuşuna basınca düzenlemeyi kapat
    BackHandler {
        onEvent(ContactEvent.CloseEditScreen)
    }

    // Düzenleme sırasında geçici olarak verileri tutmak için remember kullanıyoruz
    var editedName by remember { mutableStateOf(contact.name) }
    var editedNumber by remember { mutableStateOf(contact.phoneNumber) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kişiyi Düzenle") },
                navigationIcon = {
                    IconButton(onClick = { onEvent(ContactEvent.CloseEditScreen) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Büyük İkon
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // İsim Alanı
            OutlinedTextField(
                value = editedName,
                onValueChange = { editedName = it },
                label = { Text("Ad Soyad") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Numara Alanı
            OutlinedTextField(
                value = editedNumber,
                onValueChange = { editedNumber = it },
                label = { Text("Telefon Numarası") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Kaydet Butonu
            Button(
                onClick = {
                    val updatedContact = contact.copy(name = editedName, phoneNumber = editedNumber)
                    onEvent(ContactEvent.UpdateContact(updatedContact))
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Değişiklikleri Kaydet", fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun ContactItem(
    contact: Contact,
    onEvent: (ContactEvent) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // BURASI GÜNCELLENDİ: Tıklayınca kişiyi seç
            .clickable { onEvent(ContactEvent.SelectContact(contact)) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = contact.name.firstOrNull()?.toString()?.uppercase() ?: "?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }

        IconButton(onClick = { onEvent(ContactEvent.ToggleFavorite(contact)) }) {
            Icon(
                imageVector = if (contact.isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = "Favori",
                tint = if (contact.isFavorite) Color.Red else Color.Gray
            )
        }

        IconButton(onClick = { onEvent(ContactEvent.DeleteContact(contact)) }) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Sil",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun AddContactDialog(state: ContactState, onEvent: (ContactEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(ContactEvent.HideDialog) },
        title = { Text(text = "Yeni Kişi Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = state.name,
                    onValueChange = { onEvent(ContactEvent.SetName(it)) },
                    placeholder = { Text(text = "Ad Soyad") },
                    singleLine = true
                )
                TextField(
                    value = state.phoneNumber,
                    onValueChange = { onEvent(ContactEvent.SetPhoneNumber(it)) },
                    placeholder = { Text(text = "Telefon Numarası") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onEvent(ContactEvent.SaveContact) }) {
                Text(text = "Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ContactEvent.HideDialog) }) {
                Text(text = "İptal")
            }
        }
    )
}