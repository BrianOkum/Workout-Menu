// AGP 9 compiles Kotlin itself ("built-in Kotlin"). Declaring the Kotlin plugin here
// (without applying it) only pins the Kotlin version used for the whole build.
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
