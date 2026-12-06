package uz.muzaffariy.btstask.presentation.mapper

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.presentation.model.UiAddressM

internal fun DomainAddressM.toUi(): UiAddressM = UiAddressM(title = title, subtitle = subtitle, point = point)
