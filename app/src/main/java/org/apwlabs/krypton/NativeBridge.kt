package org.apwlabs.krypton

object NativeBridge {
    init {
        System.loadLibrary("krypton")
    }

    external fun ping(): Int
}