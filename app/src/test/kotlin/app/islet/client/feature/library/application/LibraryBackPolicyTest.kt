package app.islet.client.feature.library.application
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryBackPolicyTest {
    @Test fun batchModeIsCancelledBeforeLeavingTheFolder() {
        assertEquals(
            LibraryBackAction.Batch,
            libraryBackAction(searching = false, batchMode = true, folderOpen = true),
        )
    }

    @Test fun searchStillWinsOverBatchBecauseItIsDrawnOnTop() {
        assertEquals(
            LibraryBackAction.Search,
            libraryBackAction(searching = true, batchMode = true, folderOpen = true),
        )
    }

    @Test fun leavingFolderThenPageKeepsTheOldBehaviourOutsideBatch() {
        assertEquals(
            LibraryBackAction.Folder,
            libraryBackAction(searching = false, batchMode = false, folderOpen = true),
        )
        assertEquals(
            LibraryBackAction.None,
            libraryBackAction(searching = false, batchMode = false, folderOpen = false),
        )
    }
}
