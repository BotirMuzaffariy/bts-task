package uz.muzaffariy.btstask.domain.service

/** A map service (geocoding, routing) failed, e.g. because of a network error. */
class MapServiceException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)
