package com.example.telefonrehberi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContactState(
    val contacts: List<Contact> = emptyList(),
    val groupedContacts: Map<Char, List<Contact>> = emptyMap(),
    val isAddingContact: Boolean = false,
    val name: String = "",
    val phoneNumber: String = "",
    val searchQuery: String = "",
    val selectedContact: Contact? = null // YENİ: Düzenlenecek kişi
)

sealed interface ContactEvent {
    object SaveContact : ContactEvent
    data class SetName(val name: String) : ContactEvent
    data class SetPhoneNumber(val number: String) : ContactEvent
    object ShowDialog : ContactEvent
    object HideDialog : ContactEvent
    data class DeleteContact(val contact: Contact) : ContactEvent
    data class SetSearchQuery(val query: String) : ContactEvent
    data class ToggleFavorite(val contact: Contact) : ContactEvent
    // YENİ EVENTLER
    data class SelectContact(val contact: Contact) : ContactEvent // Kişiyi seç
    object CloseEditScreen : ContactEvent // Düzenlemeyi kapat
    data class UpdateContact(val contact: Contact) : ContactEvent // Güncellemeyi kaydet
}

class ContactViewModel(private val dao: ContactDao) : ViewModel() {

    private val _state = MutableStateFlow(ContactState())
    private val _contacts = dao.getAllContacts()

    val state: StateFlow<ContactState> = combine(_state, _contacts) { state, contacts ->
        val filteredContacts = if (state.searchQuery.isBlank()) {
            contacts
        } else {
            contacts.filter {
                it.name.contains(state.searchQuery, ignoreCase = true) ||
                        it.phoneNumber.contains(state.searchQuery)
            }
        }

        val grouped = filteredContacts.groupBy { contact ->
            contact.name.firstOrNull()?.uppercaseChar() ?: '#'
        }

        state.copy(
            contacts = filteredContacts,
            groupedContacts = grouped.toSortedMap()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ContactState())

    fun onEvent(event: ContactEvent) {
        when (event) {
            is ContactEvent.DeleteContact -> {
                viewModelScope.launch { dao.deleteContact(event.contact) }
                // Eğer silinen kişi o an düzenleniyorsa, düzenleme ekranını kapat
                if (_state.value.selectedContact == event.contact) {
                    _state.value = _state.value.copy(selectedContact = null)
                }
            }
            ContactEvent.HideDialog -> {
                _state.value = _state.value.copy(isAddingContact = false)
            }
            ContactEvent.SaveContact -> {
                val name = _state.value.name
                val number = _state.value.phoneNumber
                if (name.isBlank() || number.isBlank()) return

                val contact = Contact(name = name, phoneNumber = number)
                viewModelScope.launch { dao.insertContact(contact) }
                _state.value = _state.value.copy(
                    isAddingContact = false,
                    name = "",
                    phoneNumber = ""
                )
            }
            is ContactEvent.SetName -> {
                _state.value = _state.value.copy(name = event.name)
            }
            is ContactEvent.SetPhoneNumber -> {
                _state.value = _state.value.copy(phoneNumber = event.number)
            }
            ContactEvent.ShowDialog -> {
                _state.value = _state.value.copy(isAddingContact = true)
            }
            is ContactEvent.SetSearchQuery -> {
                _state.value = _state.value.copy(searchQuery = event.query)
            }
            is ContactEvent.ToggleFavorite -> {
                viewModelScope.launch {
                    val updatedContact = event.contact.copy(isFavorite = !event.contact.isFavorite)
                    dao.updateContact(updatedContact)
                    // Eğer favoriye alınan kişi o an düzenleniyorsa state'i güncelle
                    if (_state.value.selectedContact?.id == event.contact.id) {
                        _state.value = _state.value.copy(selectedContact = updatedContact)
                    }
                }
            }
            // YENİ İŞLEMLER
            is ContactEvent.SelectContact -> {
                _state.value = _state.value.copy(selectedContact = event.contact)
            }
            ContactEvent.CloseEditScreen -> {
                _state.value = _state.value.copy(selectedContact = null)
            }
            is ContactEvent.UpdateContact -> {
                viewModelScope.launch {
                    dao.updateContact(event.contact)
                }
                _state.value = _state.value.copy(selectedContact = null) // Kaydettikten sonra çık
            }
        }
    }
}