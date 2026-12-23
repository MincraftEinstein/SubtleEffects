package einstein.subtle_effects.data;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WarpedMap implements Map<Identifier, ParticleResources.MutableSpriteSet> {

    private final Map<ResourceKey<ParticleProvider<?>>, ParticleResources.MutableSpriteSet> spriteSets;

    public WarpedMap(Map<ResourceKey<ParticleProvider<?>>, ParticleResources.MutableSpriteSet> spriteSet) {
        this.spriteSets = spriteSet;
    }

    static ResourceKey<ParticleProvider<?>> asResKey(Identifier id) {
        return ResourceKey.create(ClientRegistries.PARTICLE_PROVIDER, id);
    }

    // region Used
    @Override
    public boolean containsKey(Object key) {
        if (key instanceof Identifier id) {
            return spriteSets.containsKey(asResKey(id));
        }
        return spriteSets.containsKey(key);
    }

    @Override
    public ParticleResources.MutableSpriteSet get(Object key) {
        if (key instanceof Identifier id) {
            return spriteSets.get(asResKey(id));
        }
        return spriteSets.get(key);
    }

    @Override
    public ParticleResources.@Nullable MutableSpriteSet put(Identifier key, ParticleResources.MutableSpriteSet value) {
        if (key instanceof Identifier id) {
            return spriteSets.put(asResKey(id), value);
        }
        return null;
    }

    @Override
    public ParticleResources.MutableSpriteSet remove(Object key) {
        if (key instanceof Identifier id) {
            return spriteSets.remove(asResKey(id));
        }
        return spriteSets.remove(key);
    }
    // endregion

    // region Unused

    @Override
    public int size() {
        return spriteSets.size();
    }

    @Override
    public boolean isEmpty() {
        return spriteSets.isEmpty();
    }

    @Override
    public boolean containsValue(Object value) {
        return spriteSets.containsValue(value);
    }


    @Override
    public void putAll(Map<? extends Identifier, ? extends ParticleResources.MutableSpriteSet> m) {
    }

    @Override
    public void clear() {
    }

    @Override
    public Set<Identifier> keySet() {
        return Set.of();
    }

    @Override
    public Collection<ParticleResources.MutableSpriteSet> values() {
        return List.of();
    }

    @Override
    public Set<Entry<Identifier, ParticleResources.MutableSpriteSet>> entrySet() {
        return Set.of();
    }

    @Override
    public boolean equals(Object o) {
        return spriteSets.equals(o);
    }

    @Override
    public int hashCode() {
        return spriteSets.hashCode();
    }
    // endregion
}
