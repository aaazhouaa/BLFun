package app.islet.client
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class AppThemePaletteTest {
    @Test fun separateContainersReadTheirOwnSettingsWithoutCopyingGlobalStyle() {
        var firstCustom = 0xFF00AA55.toInt()
        val first = AppThemePalette({ firstCustom })
        val second = AppThemePalette({ 0xFF0D9488.toInt() })
        assertEquals(Color(0xFF00AA55), first.brand)
        assertEquals(Color(0xFF0D9488), second.brand)
        firstCustom = 0xFF0D9488.toInt()
        assertEquals(second.brand, first.brand)
        assertEquals(second.brandDeep, first.brandDeep)
    }

    @Test fun customColorDerivesDeeperDarkVariant() {
        val custom = 0xFF00AA55.toInt()
        val palette = AppThemePalette({ custom })
        assertEquals(Color(0xFF00AA55), palette.brand)
        assertEquals(Color(0xFF007A3D), palette.brandDeep)
    }

    @Test fun settingsChangeInvalidatesComposeReaderWithoutWritingAnotherStyleState() {
        val custom = mutableIntStateOf(0xFF00AA55.toInt())
        val palette = AppThemePalette({ custom.intValue })
        var invalidations = 0
        val observer = SnapshotStateObserver { it() }
        observer.start()
        try {
            observer.observeReads(Unit, { invalidations++ }) { assertEquals(Color(0xFF00AA55), palette.brand) }
            custom.intValue = 0xFF0D9488.toInt()
            Snapshot.sendApplyNotifications()
            assertEquals(1, invalidations)
            assertEquals(Color(0xFF0D9488), palette.brand)
        } finally { observer.stop(); observer.clear() }
    }
}
