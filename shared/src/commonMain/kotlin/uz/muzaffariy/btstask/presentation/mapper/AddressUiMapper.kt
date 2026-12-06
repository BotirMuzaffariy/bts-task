package uz.muzaffariy.btstask.presentation.mapper

import uz.muzaffariy.btstask.domain.model.DomainAddressM
import uz.muzaffariy.btstask.presentation.model.UiAddressM

/** Drops the coordinates, which the UI does not display. */
internal fun DomainAddressM.toUi(): UiAddressM = UiAddressM(title = title, subtitle = subtitle)
