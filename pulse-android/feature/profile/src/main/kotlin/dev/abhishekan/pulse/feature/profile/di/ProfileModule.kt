package dev.abhishekan.pulse.feature.profile.di
import dev.abhishekan.pulse.core.domain.usecase.ChangePassword
import dev.abhishekan.pulse.core.domain.usecase.CreateAPIKey
import dev.abhishekan.pulse.core.domain.usecase.RevokeAPIKey
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileCurrency
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileName
import dev.abhishekan.pulse.core.domain.usecase.SaveProfileTimeZone
import dev.abhishekan.pulse.feature.profile.ProfileViewModel
import dev.abhishekan.pulse.feature.profile.apikey.CreateAPIKeyViewModel
import dev.abhishekan.pulse.feature.profile.name.EditNameViewModel
import dev.abhishekan.pulse.feature.profile.password.ChangePasswordViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val profileModule =
    module {

        factoryOf(::SaveProfileName)
        factoryOf(::SaveProfileCurrency)
        factoryOf(::SaveProfileTimeZone)
        factoryOf(::ChangePassword)

        factoryOf(::CreateAPIKey)
        factoryOf(::RevokeAPIKey)
        viewModelOf(::ProfileViewModel)
        viewModelOf(::CreateAPIKeyViewModel)
        viewModelOf(::EditNameViewModel)
        viewModelOf(::ChangePasswordViewModel)
    }
