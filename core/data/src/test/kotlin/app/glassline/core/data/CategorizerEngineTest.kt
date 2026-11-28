package app.glassline.core.data

import android.content.pm.ApplicationInfo
import app.glassline.core.model.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorizerEngineTest {

    @Test
    fun honorsUserOverridesFirst() {
        val category = CategorizerEngine.categorize(
            packageName = "com.example.game",
            label = "Chess",
            androidCategory = ApplicationInfo.CATEGORY_GAME,
            overrides = mapOf("com.example.game" to AppCategory.WORK),
        )
        assertEquals(AppCategory.WORK, category)
    }

    @Test
    fun categorizesSocialSettingsAndToolsAccurately() {
        assertEquals(
            AppCategory.FINANCE,
            CategorizerEngine.categorize(
                packageName = "com.acme.wallet",
                label = "Acme Pay",
                androidCategory = ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
        assertEquals(
            AppCategory.COMMUNICATION,
            CategorizerEngine.categorize(
                packageName = "org.thoughtcrime.securesms",
                label = "Signal",
                androidCategory = ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
        assertEquals(
            AppCategory.SETTINGS,
            CategorizerEngine.categorize(
                packageName = "com.android.settings",
                label = "Settings",
                androidCategory = ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
        assertEquals(
            AppCategory.TOOLS,
            CategorizerEngine.categorize(
                packageName = "com.example.calculator",
                label = "Calculator",
                androidCategory = ApplicationInfo.CATEGORY_UNDEFINED,
            ),
        )
    }
}
