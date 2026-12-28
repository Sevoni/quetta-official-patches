package app.quetta.patches.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.quetta.patches.shared.Constants.COMPATIBILITY_QUETTA
import java.util.logging.Logger

private val logger = Logger.getLogger("QuettaPatches")

// ibo.Z() decides whether the Chromium app menu (the 3-dot menu next to the address / search bar)
// appends the default-browser promo: a divider followed by the "Make Quetta default" row with the
// app icon (ibo.N(), built at the end of ibo.g() for both menu variants).
// It is the only caller of Z(): returning false removes that row and its divider from the menu,
// while the "Set Quetta As Default Browser" row in Settings (layout id defaultBrowser) stays.
private val DefaultBrowserMenuPromoFingerprint = Fingerprint(
    definingClass = "Libo;",
    name = "Z",
    parameters = emptyList(),
    returnType = "Z",
)

@Suppress("unused")
val removeDefaultBrowserMenuPromoPatch = patch(
    name = "Remove default browser promo from menu",
    description = "Removes the 'Make Quetta default' promo row (and its divider) from the 3-dot menu next to " +
        "the address/search bar. The 'Set Quetta As Default Browser' row in Settings is kept."
) {
    compatibleWith(COMPATIBILITY_QUETTA)

    execute {
        DefaultBrowserMenuPromoFingerprint.method.returnEarly(false)
        logger.info("Disabled default-browser promo in the app menu (ibo.Z()).")
    }
}
