package org.apwlabs.krypton

object NativeBridge {
    init {
        System.loadLibrary("vaultnative")
    }

    external fun ping(): Int
}