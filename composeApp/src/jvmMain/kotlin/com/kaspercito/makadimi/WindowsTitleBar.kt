package com.kaspercito.makadimi

import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.ptr.IntByReference
import java.awt.Window

private const val IMMERSIVE_DARK_MODE = 20
private const val CAPTION_COLOR = 35
private const val TEXT_COLOR = 36
private const val DEFAULT_COLOR = -1

private val setWindowAttribute by lazy {
    runCatching {
        NativeLibrary.getInstance("dwmapi")
            .getFunction("DwmSetWindowAttribute", Function.ALT_CONVENTION)
    }.getOrNull()
}

internal fun applyWindowsTitleBar(window: Window, dark: Boolean) {
    if (!window.isDisplayable) return
    val setter = setWindowAttribute ?: return
    runCatching {
        val handle = Native.getWindowPointer(window)
        fun set(attribute: Int, value: Int) {
            setter.invokeInt(arrayOf(handle, attribute, IntByReference(value).pointer, Int.SIZE_BYTES))
        }
        set(IMMERSIVE_DARK_MODE, if (dark) 1 else 0)
        // COLORREF stores the red channel in the low byte.
        set(CAPTION_COLOR, if (dark) 0x170F0B else DEFAULT_COLOR)
        set(TEXT_COLOR, if (dark) 0xF4E8DE else DEFAULT_COLOR)
    }
}
