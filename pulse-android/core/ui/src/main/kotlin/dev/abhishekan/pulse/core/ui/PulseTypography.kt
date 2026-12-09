package dev.abhishekan.pulse.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/*
 * Bricolage Grotesque everywhere, as on the web. This is a fixed set of styles shared with
 * the web: each style matches a text-* utility in life-tracker-frontend/app/globals.css and a
 * row in life-tracker-frontend/DESIGN.md "Typography". Change both platforms together, and
 * use a style as-is instead of copying it with a different size, weight or line height.
 * The bundled file is the variable font (opsz, wdth, wght). Browsers pick the optical
 * size from the font size automatically; Android does not, so text and display
 * families pin a representative optical size.
 */
private fun bricolage(
    weight: FontWeight,
    opticalSize: Float,
) = Font(
    R.font.bricolage_grotesque,
    weight,
    variationSettings =
        FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.Setting("opsz", opticalSize),
        ),
)

private val textWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

private val interfaceFont = FontFamily(textWeights.map { bricolage(it, opticalSize = 14f) })
private val displayFont = FontFamily(textWeights.map { bricolage(it, opticalSize = 48f) })

private fun style(
    family: FontFamily,
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
) = TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, letterSpacing = 0.sp)

@Immutable
class PulseTypeScale {
    // Titles: SemiBold, largest first. title1 is the largest size in the system.
    val title1 = style(displayFont, 44, 60, FontWeight.SemiBold)
    val title2 = style(displayFont, 32, 40, FontWeight.SemiBold)
    val title3 = style(interfaceFont, 24, 32, FontWeight.SemiBold)
    val title4 = style(interfaceFont, 20, 28, FontWeight.SemiBold)
    val title5 = style(interfaceFont, 18, 24, FontWeight.SemiBold)

    // Labels of PulseButton.
    val button = style(interfaceFont, 16, 28, FontWeight.SemiBold)

    // Body: Regular and Strong (Medium) at four sizes.
    val bodyBase = style(interfaceFont, 16, 22, FontWeight.Normal)
    val bodyBaseStrong = style(interfaceFont, 16, 22, FontWeight.Medium)
    val bodySmall = style(interfaceFont, 14, 18, FontWeight.Normal)
    val bodySmallStrong = style(interfaceFont, 14, 18, FontWeight.Medium)
    val bodyExtraSmall = style(interfaceFont, 12, 16, FontWeight.Normal)
    val bodyExtraSmallStrong = style(interfaceFont, 12, 16, FontWeight.Medium)
    val bodyMicro = style(interfaceFont, 10, 12, FontWeight.Normal)
    val bodyMicroStrong = style(interfaceFont, 10, 12, FontWeight.Medium)
}

val PulseTypography = PulseTypeScale()

// Links: a body style in the action colour, plain or underlined. Web: link-body-* utilities.
val PulseTypeScale.bodyBaseLink: TextStyle
    @Composable
    get() = bodyBase.copy(color = PulseTheme.colors.action)
val PulseTypeScale.bodyBaseLinkUnderlined: TextStyle
    @Composable
    get() = bodyBaseLink.copy(textDecoration = TextDecoration.Underline)
val PulseTypeScale.bodySmallLink: TextStyle
    @Composable
    get() = bodySmall.copy(color = PulseTheme.colors.action)
val PulseTypeScale.bodySmallLinkUnderlined: TextStyle
    @Composable
    get() = bodySmallLink.copy(textDecoration = TextDecoration.Underline)
val PulseTypeScale.bodyExtraSmallLink: TextStyle
    @Composable
    get() = bodyExtraSmall.copy(color = PulseTheme.colors.action)
val PulseTypeScale.bodyExtraSmallLinkUnderlined: TextStyle
    @Composable
    get() = bodyExtraSmallLink.copy(textDecoration = TextDecoration.Underline)
