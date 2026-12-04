package com.example.inspectionlab4

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InspectionFormTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun savesEditedFieldsAndOpensDetailsForTheSelectedRecord() {
        val database = Room.inMemoryDatabaseBuilder(
            compose.activity.applicationContext,
            InspectionDatabase::class.java,
        ).build()
        val showContent = mutableStateOf(true)
        val detailId = mutableStateOf<Long?>(null)
        try {
            val dao = database.recordDao()
            val task = InspectionTask("A203-T002", "通风设备", "A203 第2巡检点", "待巡检")
            val otherId = runBlocking {
                dao.insert(
                    InspectionRecord(
                        taskId = "other",
                        deviceName = "灭火器",
                        location = "A203",
                        inspectorName = "测试员",
                    )
                )
            }
            compose.setContent {
                if (showContent.value) {
                    MaterialTheme {
                        val id = detailId.value
                        if (id == null) {
                            InspectionForm(task, dao, onBack = {}, onSaved = { detailId.value = it })
                        } else {
                            InspectionDetailScreen(dao, id, onBack = {})
                        }
                    }
                }
            }
            compose.onNodeWithTag("address").performTextReplacement("A203 北墙")
            compose.onNodeWithTag("note").performTextReplacement("通风正常")
            compose.onNodeWithTag("save").performClick()
            waitForText("巡检详情")
            waitForText("通风正常")
            compose.onNodeWithText("地址  A203 北墙").assertIsDisplayed()

            val savedId = compose.runOnIdle { requireNotNull(detailId.value) }
            val record = runBlocking { requireNotNull(dao.observeById(savedId).first()) }
            assertEquals(task.id, record.taskId)
            assertEquals("A203 北墙", record.location)
            assertEquals("通风正常", record.note)

            compose.runOnIdle { detailId.value = otherId }
            waitForText("灭火器")
            compose.onNodeWithText("通风正常").assertDoesNotExist()
            compose.runOnIdle { detailId.value = Long.MAX_VALUE }
            waitForText("未找到该巡检记录")
        } finally {
            compose.runOnIdle { showContent.value = false }
            compose.waitForIdle()
            database.close()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
