package org.elifba.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

internal const val APP = "org.elifba.app.deneme"

// Ölçüm, dili İngilizce olan öykünücüde yapılır.
private const val TIMEOUT = 20_000L
private const val START = "Start lessons"

internal fun MacrobenchmarkScope.openHome() {
    pressHome()
    startActivityAndWait()
    waitFor(START)
}

/** Öğrencinin en çok gezdiği ekranlar; küçültmenin bozduğu bir ekran burada yakalanır. */
internal fun MacrobenchmarkScope.walkThroughApp() {
    open("Learn the letters", expect = "Alif")
    scroll()
    back()
    waitFor(START)

    open(START, expect = "Letters")
    open("Letters", expect = "Getting started")
    open("Getting started", expect = "Finished, next")
    scroll()
    repeat(3) { back() }
    waitFor(START)

    open("Tajweed lessons", expect = "Where letters are pronounced")
    open("Ghunnah", expect = null)
    scroll()
    repeat(2) { back() }
    waitFor(START)

    open("Tests", expect = "Tajweed")
    open("Tajweed", expect = "1 / 10")
    scroll()
    repeat(2) { back() }
    waitFor(START)

    open("My progress", expect = "Today")
    scroll()
    back()
    waitFor(START)
}

private fun MacrobenchmarkScope.open(text: String, expect: String?) {
    scrollTo(text)
    device.findObject(By.text(text)).click()
    if (expect != null) waitFor(expect)
}

/** Ekran küçükse öge aşağıda kalmış olabilir. */
private fun MacrobenchmarkScope.scrollTo(text: String) {
    repeat(8) {
        if (device.wait(Until.hasObject(By.text(text)), 1_000)) return
        swipeUp()
    }
    waitFor(text)
}

private fun MacrobenchmarkScope.waitFor(text: String) {
    check(device.wait(Until.hasObject(By.text(text)), TIMEOUT)) { "Ekranda yok: $text" }
}

private fun MacrobenchmarkScope.scroll() {
    device.waitForIdle()
    repeat(2) { swipeUp() }
    device.waitForIdle()
}

private fun MacrobenchmarkScope.swipeUp() {
    val x = device.displayWidth / 2
    device.swipe(x, device.displayHeight * 3 / 4, x, device.displayHeight / 4, 20)
}

private fun MacrobenchmarkScope.back() {
    device.pressBack()
    device.waitForIdle()
}
