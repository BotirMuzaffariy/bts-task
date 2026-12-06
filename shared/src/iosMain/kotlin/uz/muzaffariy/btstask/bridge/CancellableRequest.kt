package uz.muzaffariy.btstask.bridge

/** Handle for an in-flight Swift request (search or routing session). */
interface CancellableRequest {
    /** Aborts the request; its callback must not be invoked afterwards. */
    fun cancel()
}
