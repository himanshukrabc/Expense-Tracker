package com.example.expensetracker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.platform.app.InstrumentationRegistry
import androidx.core.content.ContextCompat
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LauncherIconTest {
    @Test fun launcherUsesAdaptiveIconWithThemedVariantAndExportsShareableArtwork() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val icon = context.packageManager.getApplicationIcon(context.applicationInfo)
        assertTrue(icon is AdaptiveIconDrawable)
        if(android.os.Build.VERSION.SDK_INT >= 33) assertNotNull((icon as AdaptiveIconDrawable).monochrome)
        val artwork = ContextCompat.getDrawable(context,R.drawable.ic_launcher_legacy)!!
        val bitmap = Bitmap.createBitmap(512,512,Bitmap.Config.ARGB_8888)
        artwork.setBounds(0,0,512,512)
        artwork.draw(Canvas(bitmap))
        File(context.cacheDir,"launcher-icon.png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
        bitmap.recycle()
    }
}
