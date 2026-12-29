package org.openmusic.resonance.data

import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Pure-JVM Spotify OAuth 2.0 Authorization Code + PKCE helper.
 * Lets users connect their own Spotify Developer Client ID (zero embedded secrets)
 * to browse their personal playlists and saved library metadata.
 */
object SpotifyPkceHelper {
    const val REDIRECT_URI = "resonance://spotify-callback"
    const val SCOPES = "playlist-read-private playlist-read-collaborative user-library-read"

    fun generateCodeVerifier(length: Int = 64): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
        val rng = SecureRandom()
        return buildString(length) {
            repeat(length) {
                append(chars[rng.nextInt(chars.length)])
            }
        }
    }

    fun codeChallengeS256(verifier: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildAuthorizationUrl(
        clientId: String,
        codeChallenge: String,
        redirectUri: String = REDIRECT_URI,
        state: String = "resonance_pkce"
    ): String {
        val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
        return "https://accounts.spotify.com/authorize" +
            "?client_id=${enc(clientId.trim())}" +
            "&response_type=code" +
            "&redirect_uri=${enc(redirectUri)}" +
            "&code_challenge_method=S256" +
            "&code_challenge=${enc(codeChallenge)}" +
            "&scope=${enc(SCOPES)}" +
            "&state=${enc(state)}"
    }
}
