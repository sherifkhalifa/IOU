package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testCalculatorEngine() {
    assertEquals(150.0, com.example.util.CalculatorEngine.evaluate("100 + 50") ?: 0.0, 0.001)
    assertEquals(1000.0, com.example.util.CalculatorEngine.evaluate("200 * 5") ?: 0.0, 0.001)
    assertEquals(900.0, com.example.util.CalculatorEngine.evaluate("1000 - 100") ?: 0.0, 0.001)
  }

  @Test
  fun testAvatarHelper() {
    assertEquals("SA", com.example.util.AvatarHelper.getInitials("Sherif Ahmed"))
    assertEquals("AH", com.example.util.AvatarHelper.getInitials("Ahmed"))
    assertEquals("?", com.example.util.AvatarHelper.getInitials(""))
  }
}
