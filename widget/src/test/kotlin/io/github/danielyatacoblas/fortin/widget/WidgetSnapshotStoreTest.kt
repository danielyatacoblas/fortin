package io.github.danielyatacoblas.fortin.widget

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WidgetSnapshotStoreTest {
    @Test
    fun `store starts locked and can be cleared`() {
        WidgetSnapshotStore.update(null)
        assertThat(WidgetSnapshotStore.current.value).isNull()
        WidgetSnapshotStore.update(WidgetSnapshot("Diciembre 2026", "S/ 10.00"))
        assertThat(WidgetSnapshotStore.current.value!!.totalText).isEqualTo("S/ 10.00")
        WidgetSnapshotStore.update(null)
        assertThat(WidgetSnapshotStore.current.value).isNull()
    }
}
