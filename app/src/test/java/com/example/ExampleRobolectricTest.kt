package com.example

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.DynamicIslandSettings
import com.example.ui.LauncherViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `LauncherViewModel creates with default AndroidViewModelFactory`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val store = ViewModelStore()
    val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
    val vm = ViewModelProvider(store, factory)[LauncherViewModel::class.java]
    assertNotNull(vm)
    assertFalse(vm.settings.value.overlayPanelEnabled)
    assertFalse(vm.settings.value.navGesturesEnabled)
    assertFalse(DynamicIslandSettings.fromJson(vm.settings.value.dynamicIslandJson).enabled)
    store.clear()
  }

  @Test
  fun `LauncherViewModel creates with custom Factory and keeps services disarmed on fresh install`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    LaunchServiceGuard.resetAll()
    val store = ViewModelStore()
    val vm = ViewModelProvider(store, LauncherViewModel.Factory(app))[LauncherViewModel::class.java]
    assertNotNull(vm)
    assertFalse(LaunchServiceGuard.isControlPanelArmed())
    assertFalse(LaunchServiceGuard.isDynamicIslandArmed())
    assertFalse(LaunchServiceGuard.isNavGesturesArmed())
    store.clear()
  }

  @Test
  fun `simulated update leaves service switches off and disarmed`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    LaunchServiceGuard.resetAll()
    CrashLogger.markNeedsServiceResetForTest(app)
    assertTrue(CrashLogger.needsServiceReset(app))
    val store = ViewModelStore()
    val vm = ViewModelProvider(store, LauncherViewModel.Factory(app))[LauncherViewModel::class.java]
    assertFalse(vm.settings.value.overlayPanelEnabled)
    assertFalse(vm.settings.value.navGesturesEnabled)
    assertFalse(DynamicIslandSettings.fromJson(vm.settings.value.dynamicIslandJson).enabled)
    assertFalse(LaunchServiceGuard.isControlPanelArmed())
    assertFalse(LaunchServiceGuard.isDynamicIslandArmed())
    assertFalse(LaunchServiceGuard.isNavGesturesArmed())
    store.clear()
  }

  @Test
  fun `two consecutive startup crashes trigger Safe Mode and reset clears it`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    CrashLogger.resetSafeMode(app)
    assertFalse(CrashLogger.shouldEnterSafeMode(app))

    CrashLogger.onProcessStart(app)
    CrashLogger.recordCrash(app, Thread.currentThread(), RuntimeException("crash 1"))
    assertEquals(1, CrashLogger.startupCrashCount(app))
    assertFalse(CrashLogger.shouldEnterSafeMode(app))

    CrashLogger.onProcessStart(app)
    CrashLogger.recordCrash(app, Thread.currentThread(), RuntimeException("crash 2"))
    assertEquals(2, CrashLogger.startupCrashCount(app))
    assertTrue(CrashLogger.shouldEnterSafeMode(app))
    assertTrue(CrashLogger.readLastCrash(app)?.contains("crash 2") == true)

    CrashLogger.resetSafeMode(app)
    assertFalse(CrashLogger.shouldEnterSafeMode(app))
    assertEquals(0, CrashLogger.startupCrashCount(app))
  }
}
