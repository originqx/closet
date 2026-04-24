package com.example.closet

import platform.Foundation.NSDate

actual fun nowMillis(): Long = ((NSDate().timeIntervalSinceReferenceDate + 978307200.0) * 1000.0).toLong()
