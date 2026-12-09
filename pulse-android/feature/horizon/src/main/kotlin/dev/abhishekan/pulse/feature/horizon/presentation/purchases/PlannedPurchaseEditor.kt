package dev.abhishekan.pulse.feature.horizon.presentation.purchases

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import dev.abhishekan.pulse.core.domain.model.HorizonOverview
import dev.abhishekan.pulse.core.domain.model.UserCurrency
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonStyle
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextField
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.core.ui.patterns.PulseFormLayout
import dev.abhishekan.pulse.core.ui.uiText
import dev.abhishekan.pulse.feature.horizon.R
import dev.abhishekan.pulse.feature.horizon.presentation.editor.HorizonDraft
import dev.abhishekan.pulse.feature.horizon.presentation.editor.PurchaseAmountTransformation
import dev.abhishekan.pulse.feature.horizon.presentation.editor.validPurchaseAmount
import dev.abhishekan.pulse.feature.horizon.presentation.editor.validPurchaseLink
import dev.abhishekan.pulse.feature.horizon.presentation.editor.validPurchaseName
import dev.abhishekan.pulse.core.ui.R as CoreUiR

@Composable
internal fun PlannedPurchaseEditor(
    draft: HorizonDraft,
    data: HorizonOverview?,
    busy: Boolean,
    error: UiText?,
    blocked: Boolean,
    onChange: (HorizonDraft) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    pagePadding: Dp,
    prefix: @Composable () -> Unit,
) {
    val colors = PulseTheme.colors
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val required = stringResource(R.string.pulse_horizon_purchase_required)
    val nameFocus = remember { FocusRequester() }
    val amountFocus = remember { FocusRequester() }
    val urlFocus = remember { FocusRequester() }
    var submitted by rememberSaveable(draft.id) { mutableStateOf(false) }
    var urlVisited by rememberSaveable(draft.id) { mutableStateOf(false) }
    var urlFocused by remember { mutableStateOf(false) }
    val nameError = submitted && !validPurchaseName(draft.name)
    val amountError = submitted && !validPurchaseAmount(draft.amount)
    val urlError = (submitted || urlVisited) && !validPurchaseLink(draft.url)
    val save = {
        submitted = true
        when {
            !validPurchaseName(draft.name) -> nameFocus.requestFocus()
            !validPurchaseAmount(draft.amount) -> amountFocus.requestFocus()
            !validPurchaseLink(draft.url) -> urlFocus.requestFocus()
            else -> {
                focus.clearFocus()
                keyboard?.hide()
                onSave()
            }
        }
        Unit
    }
    PulseFormLayout(
        scrollContentModifier = Modifier.padding(pagePadding),
        footer = {
            PulseFormActions(
                primary =
                    PulseFormAction(
                        stringResource(CoreUiR.string.pulse_ui_save),
                        save,
                        enabled = !busy && !blocked && data != null,
                        loading = busy,
                    ),
                secondary = PulseFormAction(stringResource(CoreUiR.string.pulse_ui_cancel), onCancel, enabled = !busy),
                modifier = Modifier.padding(horizontal = pagePadding).widthIn(max = PulseTokens.readingWidth),
            )
        },
    ) {
        prefix()
        Column(
            Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = PulseTokens.readingWidth)
                .fillMaxWidth()
                .testTag("planned-purchase-editor"),
            verticalArrangement = Arrangement.spacedBy(PulseTokens.cardPadding),
        ) {
            Column(
                Modifier.animateContentSize(tween(PulseTokens.MOTION_MILLIS)),
                verticalArrangement = Arrangement.spacedBy(PulseTokens.medium),
            ) {
                PulseTextField(
                    draft.name,
                    { onChange(draft.copy(name = it)) },
                    stringResource(R.string.pulse_horizon_purchase_name),
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocus)
                        .testTag("purchase-name")
                        .semantics { stateDescription = required },
                    enabled = !busy,
                    labelAbove = true,
                    error = if (nameError) uiText(R.string.pulse_horizon_purchase_name_error) else null,
                    placeholder = { PulseText(stringResource(R.string.pulse_horizon_purchase_name_hint), color = colors.textSecondary) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { amountFocus.requestFocus() }),
                )
                PulseTextField(
                    draft.amount,
                    { if (it.matches(Regex("[0-9]*(\\.[0-9]*)?"))) onChange(draft.copy(amount = it)) },
                    stringResource(R.string.pulse_horizon_purchase_amount),
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(
                            amountFocus,
                        ).testTag("purchase-amount")
                        .semantics { stateDescription = required },
                    enabled = !busy,
                    labelAbove = true,
                    error = if (amountError) uiText(R.string.pulse_horizon_purchase_amount_error) else null,
                    textStyle = PulseTheme.typography.title4,
                    leadingIcon = {
                        PulseText(
                            if (UserCurrency.code ==
                                "INR"
                            ) {
                                "₹"
                            } else {
                                UserCurrency.symbol()
                            },
                            style = PulseTextStyle.Title5,
                        )
                    },
                    placeholder = {
                        PulseText(
                            stringResource(R.string.pulse_horizon_purchase_amount_placeholder),
                            style = PulseTextStyle.Title4,
                            color = colors.textSecondary,
                        )
                    },
                    supportingText = {
                        PulseText(
                            stringResource(R.string.pulse_horizon_purchase_amount_hint),
                            style = PulseTextStyle.BodySmall,
                            color = colors.textSecondary,
                        )
                    },
                    visualTransformation = remember(UserCurrency.code) { PurchaseAmountTransformation(UserCurrency.code == "INR") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { urlFocus.requestFocus() }),
                )
                PulseTextField(
                    draft.url,
                    { onChange(draft.copy(url = it)) },
                    stringResource(R.string.pulse_horizon_purchase_link),
                    Modifier.fillMaxWidth().focusRequester(urlFocus).testTag("purchase-url").onFocusChanged {
                        if (urlFocused && !it.isFocused) urlVisited = true
                        urlFocused = it.isFocused
                    },
                    enabled = !busy,
                    labelAbove = true,
                    error = if (urlError) uiText(R.string.pulse_horizon_purchase_link_error) else null,
                    leadingIcon = { PurchaseIcon(if (urlError) R.drawable.pulse_purchase_error else R.drawable.pulse_purchase_link) },
                    trailingIcon = {
                        if (draft.url.isNotEmpty()) {
                            PulseButton(
                                stringResource(R.string.pulse_horizon_purchase_clear_link),
                                { onChange(draft.copy(url = "")) },
                                enabled = !busy,
                                style = PulseButtonStyle.Icon,
                            ) {
                                PurchaseIcon(R.drawable.pulse_purchase_clear)
                            }
                        }
                    },
                    placeholder = { PulseText(stringResource(R.string.pulse_horizon_purchase_link_hint), color = colors.textSecondary) },
                    supportingText = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(PulseTokens.small),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (draft.url.isNotBlank() && validPurchaseLink(draft.url)) PurchaseIcon(R.drawable.pulse_purchase_check)
                            PulseText(
                                stringResource(
                                    if (draft.url.isNotBlank() &&
                                        validPurchaseLink(draft.url)
                                    ) {
                                        R.string.pulse_horizon_purchase_link_valid
                                    } else {
                                        R.string.pulse_horizon_purchase_link_help
                                    },
                                ),
                                style = PulseTextStyle.BodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (!busy && !blocked && data != null) save() }),
                )
            }
            error?.let { PulseText(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error) }
            if (data == null || blocked) {
                PulseText(
                    stringResource(
                        if (blocked) R.string.pulse_horizon_purchase_review_needed else R.string.pulse_horizon_purchase_loading_needed,
                    ),
                    style = PulseTextStyle.BodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun PurchaseIcon(resource: Int) {
    Icon(painterResource(resource), null, Modifier.size(PulseTokens.cardPadding), tint = PulseTheme.colors.textPrimary)
}
