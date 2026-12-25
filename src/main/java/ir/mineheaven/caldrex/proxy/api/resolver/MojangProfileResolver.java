package ir.mineheaven.caldrex.proxy.api.resolver;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Resolves and caches profiles, falling back to Minecraft Services when the Mojang request fails. */
public class MojangProfileResolver implements Resolver {
    private static final String MOJANG_API_URL = "https://api.mojang.com/users/profiles/minecraft/%s";
    private static final String MINECRAFTSERVICES_API_URL = "https://api.minecraftservices.com/minecraft/profile/lookup/name/%s";
    private static final String API_ERROR = "API returned an unexpected status code: %s";
    private static final String FETCH_ERROR = "Could not fetch profile! Mojang error: %s; Minecraft error: %s";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3L);
    private final Gson gson;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build();
    private final Cache<String, Optional<Profile>> profileCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(45L)).build();

    public MojangProfileResolver(Gson gson) {
        this.gson = Objects.requireNonNull(gson);
    }

    public Optional<Profile> fetchProfile(String username) {
        return this.profileCache.get(username.toLowerCase(Locale.ROOT), (name) -> {
            try {
                return this.fetchProfileFromCustomAPI(MOJANG_API_URL, name);
            } catch (IOException | InterruptedException mojangFailure) {
                try {
                    return this.fetchProfileFromCustomAPI(MINECRAFTSERVICES_API_URL, name);
                } catch (IOException | InterruptedException minecraftFailure) {
                    throw new ResolverException(String.format(FETCH_ERROR, mojangFailure.getMessage(), minecraftFailure.getMessage()));
                }
            }
        });
    }

    private Optional<Profile> fetchProfileFromCustomAPI(String endpoint, String username) throws IOException, InterruptedException {
        String url = String.format(endpoint, username);
        HttpRequest request = HttpRequest.newBuilder().timeout(REQUEST_TIMEOUT).uri(URI.create(url)).build();
        HttpResponse<String> response = this.client.send(request, BodyHandlers.ofString());
        switch (response.statusCode()) {
            case 200:
                JsonObject profile = this.gson.fromJson(response.body(), JsonObject.class);
                String id = profile.get("id").getAsString();
                String name = profile.get("name").getAsString();
                return Optional.of(Profile.of(id, name));
            case 204:
            case 404:
                return Optional.empty();
            default:
                throw new IOException(String.format(API_ERROR, response.statusCode()));
        }
    }
}
