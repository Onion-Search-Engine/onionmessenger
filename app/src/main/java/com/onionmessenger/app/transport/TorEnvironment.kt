package com.onionmessenger.app.transport

import io.matthewnelson.kmp.tor.resource.exec.tor.ResourceLoaderTorExec
import io.matthewnelson.kmp.tor.runtime.TorRuntime
import io.matthewnelson.kmp.tor.runtime.service.TorServiceConfig

/**
 * Runs tor in kmp-tor's background service. The app's own ConnectionService is what keeps the
 * process alive and shows the notification, for all transports together.
 */
fun androidTorEnvironment(directory: String? = null): TorRuntime.Environment = TorServiceConfig.Builder {
    // Swiping the app away must not take the user offline. "Disconnect" in the notification does.
    stopServiceOnTaskRemoved = false
}.let { config ->
    // [directory] for the cover profile, which has an address of its own.
    if (directory == null) config.newEnvironment(ResourceLoaderTorExec::getOrCreate)
    else config.newEnvironment(directory, ResourceLoaderTorExec::getOrCreate)
}
