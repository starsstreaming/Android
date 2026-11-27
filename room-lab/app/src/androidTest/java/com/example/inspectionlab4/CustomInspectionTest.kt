package com.example.inspectionlab4

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomInspectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun enteredEquipmentAndClassroomAreSavedAndDisplayed() {
        val database = Room.inMemoryDatabaseBuilder(
            compose.activity.applicationContext,
            InspectionDatabase::class.java,
        ).build()
        val showHistory = mutableStateOf(true)
        try {
            val dao = database.recordDao()
            compose.setContent {
                MaterialTheme { if (showHistory.value) InspectionHistoryScreen(dao, onBack = {}) }
            }

            compose.onNodeWithText("自定义巡检").performClick()
            compose.onNodeWithText("保存巡检").assertIsNotEnabled()
            compose.onNodeWithTag("customDeviceName").performTextInput(" 数字示波器 ")
            compose.onNodeWithText("保存巡检").assertIsNotEnabled()
            compose.onNodeWithTag("customClassroom").performTextInput(" B405 创新实验室 ")
            compose.onNodeWithText("保存巡检").performClick()

            compose.waitUntil(10_000) {
                compose.onAllNodesWithText("已保存巡检记录").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("确定").performClick()
            compose.onNodeWithText("数字示波器", substring = true).assertIsDisplayed()
            compose.onNodeWithText("B405 创新实验室", substring = true).assertIsDisplayed()
            val record = runBlocking { dao.observeAll().first().single() }
            assertEquals("数字示波器", record.deviceName)
            assertEquals("B405 创新实验室", record.location)
            assertTrue(record.taskId.startsWith("CUSTOM-"))
        } finally {
            compose.runOnIdle { showHistory.value = false }
            compose.waitForIdle()
            database.close()
        }
    }
}
