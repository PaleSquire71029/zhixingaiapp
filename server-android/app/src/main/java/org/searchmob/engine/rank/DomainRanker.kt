package org.searchmob.engine.rank

import java.net.URI

/**
 * Minimal URL-host helper retained from the upstream engine package contract.
 * The embedded aggregator only needs host extraction for its navigational relevance boost;
 * preference-based ranking rules and AI-slop filtering remain outside this S-017 scope.
 */
object DomainRanker {
    fun host(url: String): String? =
        runCatching { URI(url.trim()).host?.lowercase()?.removePrefix("www.") }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
}
