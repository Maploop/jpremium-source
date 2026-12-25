package ir.mineheaven.caldrex.proxy.api.resolver;

import ir.mineheaven.caldrex.common.CaldrexUtils;

import java.util.UUID;

public record Profile(UUID id, String name) {
    public static Profile of(String uuid, String name) {
        return new Profile(CaldrexUtils.parseTrimmedUUID(uuid), name);
    }
}
