package com.michaelsebero.portium.mods107.api;

/** Forge 1.7.10's {@code GameRegistry.UniqueIdentifier}: a mod id and a name. */
public final class UniqueIdentifier {

    public final String modId;
    public final String name;

    public UniqueIdentifier(String modId, String name) {
        this.modId = modId;
        this.name = name;
    }

    public UniqueIdentifier(String string) {
        String[] parts = string.split(":", 2);
        this.modId = parts.length > 1 ? parts[0] : "minecraft";
        this.name = parts.length > 1 ? parts[1] : parts[0];
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof UniqueIdentifier && ((UniqueIdentifier) other).modId.equals(this.modId) && ((UniqueIdentifier) other).name.equals(this.name);
    }

    @Override
    public int hashCode() {
        return 31 * this.modId.hashCode() + this.name.hashCode();
    }

    @Override
    public String toString() {
        return this.modId + ":" + this.name;
    }
}
