package uz.muzaffariy.btstask.core.base

/** Marker for the complete, immutable state of a screen. */
interface BaseState

/** Marker for user actions and reports flowing from the UI into a ViewModel. */
interface BaseIntent

/** Marker for one-off commands flowing from a ViewModel to the UI (navigation, permission requests, ...). */
interface BaseEvent
