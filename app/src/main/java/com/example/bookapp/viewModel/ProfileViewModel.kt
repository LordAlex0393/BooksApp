package com.example.bookapp.viewModel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookapp.models.BookList
import com.example.bookapp.models.UserSession
import com.example.bookapp.repositories.BookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: BookRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _bookLists = MutableStateFlow<List<BookList>>(emptyList())
    val bookLists: StateFlow<List<BookList>> = _bookLists.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadUserBookLists(userId: String, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                if (forceRefresh) {
                    repository.clearCache()
                }
                _bookLists.value = repository.getUserBookLists(userId)
                    .filter { it.creator_id == userId }
            } catch (e: Exception) {
                _error.value = when (e) {
                    is NoInternetException -> "Нет интернет-соединения"
                    is ServerException -> "Ошибка сервера"
                    else -> "Не удалось загрузить данные"
                }
                Log.e("ProfileViewModel", "Error loading books", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun removeBookFromList(listId: String, bookId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.removeBookFromList(listId, bookId)
                UserSession.currentUser.value?.id?.let { userId ->
                    loadUserBookLists(userId, forceRefresh = true)
                }
                onComplete()
            } catch (e: Exception) {
                _error.value = "Не удалось удалить книгу из списка"
            }
        }
    }

    fun createBookList(userId: String, listName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                if (!repository.isListNameUnique(userId, listName)) {
                    _error.value = "Список с таким именем уже существует"
                    return@launch
                }

                repository.createBookList(userId, listName)
                repository.clearCache()
                _bookLists.value = repository.getUserBookLists(userId)
                    .filter { it.creator_id == userId }
                onSuccess()
            } catch (e: Exception) {
                _error.value = e.message ?: "Ошибка создания списка"
            }
        }
    }

    fun deleteBookList(listId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                repository.deleteBookList(listId)
                UserSession.currentUser.value?.id?.let { userId ->
                    loadUserBookLists(userId, true)
                }
                onSuccess()
            } catch (e: Exception) {
                _error.value = "Не удалось удалить список: ${e.message}"
                Log.e("ProfileViewModel", "Error deleting list", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}

class NoInternetException : Exception()
class ServerException : Exception()
