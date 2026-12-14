package dev.abhishekan.pulse.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.asString
import dev.abhishekan.pulse.core.ui.bodyBaseLink
import dev.abhishekan.pulse.core.ui.bodyBaseLinkUnderlined
import dev.abhishekan.pulse.core.ui.bodyExtraSmallLink
import dev.abhishekan.pulse.core.ui.bodyExtraSmallLinkUnderlined
import dev.abhishekan.pulse.core.ui.bodySmallLink
import dev.abhishekan.pulse.core.ui.bodySmallLinkUnderlined

/** The fixed Pulse text styles. Each maps 1:1 to a PulseTypography style and a web text-* / link-* utility. */
enum class PulseTextStyle {
    Title1,
    Title2,
    Title3,
    Title4,
    Title5,
    Button,
    BodyBase,
    BodyBaseStrong,
    BodySmall,
    BodySmallStrong,
    BodyExtraSmall,
    BodyExtraSmallStrong,
    BodyMicro,
    BodyMicroStrong,
    BodyBaseLink,
    BodyBaseLinkUnderlined,
    BodySmallLink,
    BodySmallLinkUnderlined,
    BodyExtraSmallLink,
    BodyExtraSmallLinkUnderlined,
}

/** The PulseTypography style behind a [PulseTextStyle]. */
val PulseTextStyle.textStyle: TextStyle
    @Composable
    get() {
        val typography = PulseTheme.typography
        return when (this) {
            PulseTextStyle.Title1 -> typography.title1
            PulseTextStyle.Title2 -> typography.title2
            PulseTextStyle.Title3 -> typography.title3
            PulseTextStyle.Title4 -> typography.title4
            PulseTextStyle.Title5 -> typography.title5
            PulseTextStyle.Button -> typography.button
            PulseTextStyle.BodyBase -> typography.bodyBase
            PulseTextStyle.BodyBaseStrong -> typography.bodyBaseStrong
            PulseTextStyle.BodySmall -> typography.bodySmall
            PulseTextStyle.BodySmallStrong -> typography.bodySmallStrong
            PulseTextStyle.BodyExtraSmall -> typography.bodyExtraSmall
            PulseTextStyle.BodyExtraSmallStrong -> typography.bodyExtraSmallStrong
            PulseTextStyle.BodyMicro -> typography.bodyMicro
            PulseTextStyle.BodyMicroStrong -> typography.bodyMicroStrong
            PulseTextStyle.BodyBaseLink -> typography.bodyBaseLink
            PulseTextStyle.BodyBaseLinkUnderlined -> typography.bodyBaseLinkUnderlined
            PulseTextStyle.BodySmallLink -> typography.bodySmallLink
            PulseTextStyle.BodySmallLinkUnderlined -> typography.bodySmallLinkUnderlined
            PulseTextStyle.BodyExtraSmallLink -> typography.bodyExtraSmallLink
            PulseTextStyle.BodyExtraSmallLinkUnderlined -> typography.bodyExtraSmallLinkUnderlined
        }
    }

@Composable
fun PulseText(
    text: String,
    modifier: Modifier = Modifier,
    style: PulseTextStyle = PulseTextStyle.BodyBase,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    PulseText(
        text,
        modifier,
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
        style = style.textStyle,
    )
}

@Composable
fun PulseText(
    text: UiText,
    modifier: Modifier = Modifier,
    style: PulseTextStyle = PulseTextStyle.BodyBase,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) = PulseText(text.asString(), modifier, style, color, textAlign, maxLines, overflow)

/** Text with a PulseTypography style passed directly, for example from a component parameter. */
@Composable
fun PulseText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

/** Rich text, including inline links, styled with Pulse typography tokens. */
@Composable
fun PulseText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = PulseTheme.typography.bodySmall,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(text = text, modifier = modifier, style = style, color = color, textAlign = textAlign, maxLines = maxLines, overflow = overflow)
}
