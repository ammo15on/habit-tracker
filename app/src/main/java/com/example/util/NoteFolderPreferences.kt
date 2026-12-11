package com.example.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DeletedSubfolderRecord(
  val subject: String,
  val subfolderName: String,
  val deletedAt: Long
)

class NoteFolderPreferences(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("note_folder_preferences", Context.MODE_PRIVATE)

  private val _customSubjects = MutableStateFlow(loadCustomSubjects())
  val customSubjects: StateFlow<List<String>> = _customSubjects.asStateFlow()

  private val _customSubfolders = MutableStateFlow(loadCustomSubfolders())
  val customSubfolders: StateFlow<Map<String, List<String>>> = _customSubfolders.asStateFlow()

  private val _deletedSubfolders = MutableStateFlow(loadDeletedSubfolders())
  val deletedSubfolders: StateFlow<List<DeletedSubfolderRecord>> = _deletedSubfolders.asStateFlow()

  private fun loadCustomSubjects(): List<String> {
    val raw = prefs.getString(KEY_CUSTOM_SUBJECTS, "[]") ?: "[]"
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun loadCustomSubfolders(): Map<String, List<String>> {
    val raw = prefs.getString(KEY_CUSTOM_SUBFOLDERS, "{}") ?: "{}"
    return try {
      val obj = JSONObject(raw)
      val map = mutableMapOf<String, List<String>>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val subj = keys.next()
        val arr = obj.optJSONArray(subj)
        if (arr != null) {
          val list = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
          if (list.isNotEmpty()) map[subj] = list
        }
      }
      map
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun loadDeletedSubfolders(): List<DeletedSubfolderRecord> {
    val raw = prefs.getString(KEY_DELETED_SUBFOLDERS, "[]") ?: "[]"
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { idx ->
        val o = arr.optJSONObject(idx) ?: return@mapNotNull null
        val subj = o.optString("subject", "").trim()
        val sub = o.optString("subfolderName", "").trim()
        val deletedAt = o.optLong("deletedAt", 0L)
        if (subj.isNotBlank() && sub.isNotBlank()) {
          DeletedSubfolderRecord(subj, sub, deletedAt)
        } else null
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun addCustomSubject(subjectName: String) {
    val trimmed = subjectName.trim()
    if (trimmed.isBlank()) return
    val current = _customSubjects.value.toMutableList()
    if (current.none { it.equals(trimmed, ignoreCase = true) }) {
      current.add(trimmed)
      saveSubjectsList(current)
    }
  }

  fun renameCustomSubject(oldName: String, newName: String) {
    val old = oldName.trim()
    val new = newName.trim()
    if (old.isBlank() || new.isBlank()) return
    val current = _customSubjects.value.toMutableList()
    val idx = current.indexOfFirst { it.equals(old, ignoreCase = true) }
    if (idx != -1) {
      current[idx] = new
      saveSubjectsList(current)
    } else {
      addCustomSubject(new)
    }
    val subsMap = _customSubfolders.value.toMutableMap()
    val matchingKey = subsMap.keys.firstOrNull { it.equals(old, ignoreCase = true) }
    if (matchingKey != null) {
      val subList = subsMap.remove(matchingKey).orEmpty()
      val merged = (subsMap[new].orEmpty() + subList).distinctBy { it.lowercase() }
      if (merged.isNotEmpty()) subsMap[new] = merged
      saveSubfoldersMap(subsMap)
    }
  }

  fun deleteCustomSubject(subjectName: String) {
    val subj = subjectName.trim()
    if (subj.isBlank()) return
    val current = _customSubjects.value.filter { !it.equals(subj, ignoreCase = true) }
    saveSubjectsList(current)
    val subsMap = _customSubfolders.value.toMutableMap()
    val matchingKey = subsMap.keys.firstOrNull { it.equals(subj, ignoreCase = true) }
    if (matchingKey != null) {
      subsMap.remove(matchingKey)
      saveSubfoldersMap(subsMap)
    }
  }

  fun addCustomSubfolder(subjectName: String, subfolderName: String) {
    val subj = subjectName.trim()
    val sub = subfolderName.trim()
    if (subj.isBlank() || sub.isBlank()) return
    // If this subfolder was previously in Recycle Bin, un-mark it as deleted
    val remainingDeleted = _deletedSubfolders.value.filterNot {
      it.subject.equals(subj, ignoreCase = true) && it.subfolderName.equals(sub, ignoreCase = true)
    }
    if (remainingDeleted.size != _deletedSubfolders.value.size) {
      saveDeletedSubfolders(remainingDeleted)
    }
    val current = _customSubfolders.value.toMutableMap()
    val key = current.keys.firstOrNull { it.equals(subj, ignoreCase = true) } ?: subj
    val existing = current[key]?.toMutableList() ?: mutableListOf()
    if (existing.none { it.equals(sub, ignoreCase = true) }) {
      existing.add(sub)
      current[key] = existing
      saveSubfoldersMap(current)
    }
  }

  fun renameCustomSubfolder(subjectName: String, oldSub: String, newSub: String) {
    val subj = subjectName.trim()
    val old = oldSub.trim()
    val new = newSub.trim()
    if (subj.isBlank() || old.isBlank() || new.isBlank()) return
    val subsMap = _customSubfolders.value.toMutableMap()
    val key = subsMap.keys.firstOrNull { it.equals(subj, ignoreCase = true) } ?: subj
    val list = subsMap[key]?.toMutableList() ?: mutableListOf()
    val idx = list.indexOfFirst { it.equals(old, ignoreCase = true) }
    if (idx != -1) {
      list[idx] = new
    } else if (list.none { it.equals(new, ignoreCase = true) }) {
      list.add(new)
    }
    subsMap[key] = list
    saveSubfoldersMap(subsMap)
  }

  fun moveCustomSubfolder(oldSubject: String, subfolderName: String, newSubject: String) {
    val oldSubj = oldSubject.trim()
    val sub = subfolderName.trim()
    val newSubj = newSubject.trim()
    if (oldSubj.isBlank() || sub.isBlank() || newSubj.isBlank()) return
    deleteCustomSubfolder(oldSubj, sub)
    addCustomSubfolder(newSubj, sub)
  }

  fun deleteCustomSubfolder(subjectName: String, subfolderName: String) {
    val subj = subjectName.trim()
    val sub = subfolderName.trim()
    if (subj.isBlank() || sub.isBlank()) return
    val subsMap = _customSubfolders.value.toMutableMap()
    val key = subsMap.keys.firstOrNull { it.equals(subj, ignoreCase = true) }
    if (key != null) {
      val list = subsMap[key]?.filter { !it.equals(sub, ignoreCase = true) }
      if (list != null) {
        if (list.isNotEmpty()) {
          subsMap[key] = list
        } else {
          subsMap.remove(key)
        }
        saveSubfoldersMap(subsMap)
      }
    }
  }

  fun softDeleteSubfolder(subjectName: String, subfolderName: String, deletedAt: Long = System.currentTimeMillis()) {
    val subj = subjectName.trim()
    val sub = subfolderName.trim()
    if (subj.isBlank() || sub.isBlank()) return
    deleteCustomSubfolder(subj, sub)
    val current = _deletedSubfolders.value.filterNot {
      it.subject.equals(subj, ignoreCase = true) && it.subfolderName.equals(sub, ignoreCase = true)
    }.toMutableList()
    current.add(0, DeletedSubfolderRecord(subj, sub, deletedAt))
    saveDeletedSubfolders(current)
  }

  fun recoverDeletedSubfolder(record: DeletedSubfolderRecord) {
    val current = _deletedSubfolders.value.filterNot {
      it.subject.equals(record.subject, ignoreCase = true) &&
        it.subfolderName.equals(record.subfolderName, ignoreCase = true)
    }
    saveDeletedSubfolders(current)
    addCustomSubfolder(record.subject, record.subfolderName)
  }

  fun permanentlyDeleteSubfolder(record: DeletedSubfolderRecord) {
    val current = _deletedSubfolders.value.filterNot {
      it.subject.equals(record.subject, ignoreCase = true) &&
        it.subfolderName.equals(record.subfolderName, ignoreCase = true)
    }
    saveDeletedSubfolders(current)
  }

  fun importFolders(subjects: List<String>, subfolders: Map<String, List<String>>) {
    val mergedSubjects = (_customSubjects.value + subjects).map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    saveSubjectsList(mergedSubjects)

    val mergedSubs = _customSubfolders.value.toMutableMap()
    subfolders.forEach { (k, v) ->
      val cur = (mergedSubs[k] ?: emptyList()) + v
      mergedSubs[k] = cur.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    }
    saveSubfoldersMap(mergedSubs)
  }

  private fun saveSubjectsList(list: List<String>) {
    val distinct = list.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    val arr = JSONArray()
    distinct.forEach { arr.put(it) }
    prefs.edit().putString(KEY_CUSTOM_SUBJECTS, arr.toString()).apply()
    _customSubjects.value = distinct
  }

  private fun saveSubfoldersMap(map: Map<String, List<String>>) {
    val obj = JSONObject()
    map.forEach { (k, v) ->
      val arr = JSONArray()
      v.forEach { arr.put(it) }
      obj.put(k, arr)
    }
    prefs.edit().putString(KEY_CUSTOM_SUBFOLDERS, obj.toString()).apply()
    _customSubfolders.value = map
  }

  private fun saveDeletedSubfolders(list: List<DeletedSubfolderRecord>) {
    val arr = JSONArray()
    list.forEach { rec ->
      arr.put(JSONObject().apply {
        put("subject", rec.subject)
        put("subfolderName", rec.subfolderName)
        put("deletedAt", rec.deletedAt)
      })
    }
    prefs.edit().putString(KEY_DELETED_SUBFOLDERS, arr.toString()).apply()
    _deletedSubfolders.value = list
  }

  companion object {
    private const val KEY_CUSTOM_SUBJECTS = "key_custom_subjects"
    private const val KEY_CUSTOM_SUBFOLDERS = "key_custom_subfolders"
    private const val KEY_DELETED_SUBFOLDERS = "key_deleted_subfolders"
  }
}

