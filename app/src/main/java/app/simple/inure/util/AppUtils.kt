package app.simple.inure.util

import app.simple.inure.BuildConfig

@Suppress("KotlinConstantConditions")
object AppUtils {


    /** The Play flavor was removed from the JoseloFarias fork. */
    fun isPlayFlavor(): Boolean = false

    /**
     * Returns true for the JoseloFarias fork flavor
     */
    fun isJoseloFariasFlavor(): Boolean {
        return BuildConfig.FLAVOR == "joselofarias"
    }

    /**
     * Returns true if the flavor is beta
     */
    fun isBetaFlavor(): Boolean {
        return BuildConfig.FLAVOR == "beta"
    }

    /**
     * Returns true if DEBUG
     */
    fun isDebug(): Boolean {
        return BuildConfig.DEBUG
    }

}
