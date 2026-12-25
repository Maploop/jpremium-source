package ir.mineheaven.caldrex.proxy.api.resolver;

import java.util.Optional;

public interface Resolver {
    Optional<Profile> fetchProfile(String username);
}
