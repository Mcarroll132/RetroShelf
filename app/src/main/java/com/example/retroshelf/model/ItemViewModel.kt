package com.example.retroshelf.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.retroshelf.R
import com.example.retroshelf.data.ItemDao
import com.example.retroshelf.data.ItemEntity
import com.example.retroshelf.util.ItemCategory
import com.example.retroshelf.util.SampleData
import com.example.retroshelf.util.SortOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * One ViewModel shared by every Room screen (Collection, Wishlist, Item details, Add/Edit and
 * Statistics as they are added), like the shared NoteViewModel in the Room labs. Reads come straight from the DAO
 * as Flows, so the screens update by themselves; every write goes through [write].
 */
class ItemViewModel(private val dao: ItemDao) : ViewModel() {

    // ---- Errors: MainActivity shows these in a snackbar ----

    private val _error = MutableStateFlow<Int?>(null)
    /** String resource of the last error, or null. */
    val error = _error.asStateFlow()

    fun clearError() {
        _error.value = null
    }

    // ---- Lists ----

    /** Owned items. The search text, category filter and sort order are all applied by the SQL query. */
    fun collection(query: String, category: ItemCategory?, sort: SortOrder): Flow<List<ItemEntity>> =
        dao.search(query.trim(), category?.key.orEmpty(), sort.key)

    fun wishlist(sort: SortOrder): Flow<List<ItemEntity>> = dao.observeWishlist(sort.key)

    /** One item; emits null once it has been deleted. */
    fun item(id: Long): Flow<ItemEntity?> = dao.observeById(id)

    // ---- Writes (INSERT / UPDATE / DELETE) ----

    /** INSERTs a new item (id 0) or UPDATEs an existing one. */
    fun save(item: ItemEntity) {
        write { if (item.itemId == 0L) dao.insert(item) else dao.update(item) }
    }

    fun delete(item: ItemEntity) {
        write { dao.delete(item) }
    }

    /** Undo for delete: puts the same row (same id) back. */
    fun restore(item: ItemEntity) {
        write { dao.insert(item) }
    }

    /** Fills an empty collection with a few example items so the app can be tried out. */
    fun addSampleItems() {
        write { dao.insertAll(SampleData.items()) }
    }

    // ---- Helpers ----

    /** Runs a database write in the background; a failure becomes a snackbar message instead of a crash. */
    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _error.value = R.string.error_saving
            }
        }
    }

    class Factory(private val dao: ItemDao) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ItemViewModel::class.java))
            @Suppress("UNCHECKED_CAST")
            return ItemViewModel(dao) as T
        }
    }
}
