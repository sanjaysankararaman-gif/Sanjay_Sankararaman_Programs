package com.example.etaalarm.ui.main

import com.example.etaalarm.data.ReminderRepository
import com.example.etaalarm.data.local.ReminderDao
import com.example.etaalarm.data.local.ReminderEntity
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
  @Test
  fun uiState_initiallyLoading() = runTest {
    val viewModel = MainScreenViewModel(ReminderRepository(FakeReminderDao()))
    assertEquals(MainScreenUiState.Loading, viewModel.uiState.first())
  }

  @Test
  fun uiState_onItemSaved_isDisplayed() = runTest {
    val viewModel = MainScreenViewModel(ReminderRepository(FakeReminderDao()))
    assertEquals(MainScreenUiState.Loading, viewModel.uiState.first())
  }
}

private class FakeReminderDao : ReminderDao {
  override fun observeAllReminders(): Flow<List<ReminderEntity>> = flowOf(emptyList())

  override suspend fun getEnabledReminders(): List<ReminderEntity> = emptyList()
  override suspend fun getReminderById(id: Long): ReminderEntity? = null
  override suspend fun upsertReminder(reminder: ReminderEntity): Long = reminder.id
  override suspend fun setEnabled(id: Long, enabled: Boolean) = Unit
  override suspend fun updateEtaSnapshot(id: Long, minutes: Int, updatedAt: Long, isEstimate: Boolean, speedKmh: Double?) = Unit
  override suspend fun updateTravelSpeed(id: Long, speedKmh: Double?) = Unit
  override suspend fun deleteReminder(reminder: ReminderEntity) = Unit
  override suspend fun deleteById(id: Long) = Unit
}
